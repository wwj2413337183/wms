package com.fast.wms.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fast.system.utils.SecurityUtils;
import com.fast.wms.domain.*;
import com.fast.wms.mapper.*;
import com.fast.wms.service.IStockMoveService;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.text.SimpleDateFormat;
import java.util.Date;

/**
 * 移库单 业务处理
 */
@Service
public class StockMoveServiceImpl implements IStockMoveService {
    @Resource
    private StockMoveMapper stockMoveMapper;
    //校验单据的仓库/商品/库位时直查这些基础数据表
    @Resource
    private WarehouseMapper warehouseMapper;
    @Resource
    private GoodsMapper goodsMapper;
    @Resource
    private LocationMapper locationMapper;
    //库位归属校验要上溯一层: 库位→库区→仓库
    @Resource
    private AreaMapper areaMapper;
    //执行移库时增减库存与写流水
    @Resource
    private InventoryMapper inventoryMapper;
    @Resource
    private InventoryLogMapper inventoryLogMapper;

    /**
     * 分页查询移库单列表
     * @param page 分页对象
     * @param stockMove 查询参数(单号/状态/仓库/商品关键词/时间段)
     * @return 分页结果
     */
    @Override
    public Page<StockMove> selectStockMoveList(Page<StockMove> page, StockMove stockMove) {
        return stockMoveMapper.selectStockMoveList(page, stockMove);
    }

    /**
     * 根据移库单ID查询移库单详情
     * @param moveId 移库单ID
     * @return 移库单(联表带出名称编码)
     */
    @Override
    public StockMove selectStockMoveByMoveId(Long moveId) {
        return stockMoveMapper.selectStockMoveByMoveId(moveId);
    }

    /**
     * 新增移库单(待移库, 单号由后端生成)
     * @param stockMove 移库单
     * @return 是否新增成功
     */
    @Override
    public int insertStockMove(StockMove stockMove) {
        //校验单据
        checkStockMove(stockMove);

        //生成单号, 并填充制单人和初始状态
        stockMove.setMoveNo(generateMoveNo());
        stockMove.setStatus(0);
        stockMove.setCreateBy(SecurityUtils.getLoginUser().getUsername());

        //执行插入
        return stockMoveMapper.insert(stockMove);
    }

    /**
     * 修改移库单(仅待移库状态可改)
     * @param stockMove 移库单
     * @return 是否修改成功
     */
    @Override
    public int updateStockMove(StockMove stockMove) {
        StockMove exist = stockMoveMapper.selectById(stockMove.getMoveId());
        if (exist == null) {
            throw new RuntimeException("移库单不存在");
        }
        if (exist.getStatus() != 0) {
            throw new RuntimeException("只有待移库状态的移库单才能修改");
        }

        //校验单据
        checkStockMove(stockMove);

        stockMove.setMoveNo(exist.getMoveNo());
        stockMove.setCreateBy(exist.getCreateBy());
        stockMove.setStatus(0);

        return stockMoveMapper.updateById(stockMove);
    }

    /**
     * 删除移库单(仅待移库状态可删)
     * @param moveIds 移库单ID数组
     * @return 删除的行数
     */
    @Override
    @Transactional
    public int deleteStockMoveByMoveIds(Long[] moveIds) {
        int rows = 0;
        for (Long moveId : moveIds) {
            StockMove exist = stockMoveMapper.selectById(moveId);
            if (exist == null) {
                continue;
            }
            if (exist.getStatus() != 0) {
                throw new RuntimeException("移库单'" + exist.getMoveNo() + "'不是待移库状态, 不能删除");
            }
            rows += stockMoveMapper.deleteById(moveId);
        }
        return rows;
    }

    /**
     * 执行移库(待移库 0 → 已完成 1): 源库位扣减、目标库位累加, 同事务写两条库存流水
     * @param moveId 移库单ID
     * @return 是否执行成功
     */
    @Override
    @Transactional
    public int executeMove(Long moveId) {
        //用联表查询: 报错消息需要带出商品名称/库位编码, 基础 selectById 只有数据库字段
        StockMove exist = stockMoveMapper.selectStockMoveByMoveId(moveId);
        if (exist == null) {
            throw new RuntimeException("移库单不存在");
        }
        if (exist.getStatus() != 0) {
            throw new RuntimeException("只有待移库状态的移库单才能执行移库");
        }

        //校验之前的库位和移库后的库位
        checkLocationBelong(exist.getFromLocationId(), exist.getWarehouseId());
        checkLocationBelong(exist.getToLocationId(), exist.getWarehouseId());

        Inventory fromInventory = checkFromInventory(exist.getWarehouseId(), exist.getFromLocationId(),
                exist.getGoodsId(), exist.getBatchNo(), exist.getGoodsName(), exist.getFromLocationCode(), exist.getQty());
        int fromBefore = fromInventory.getQty();

        //将移库之前的库位的该商品库存扣减
        Inventory fromUpdate = new Inventory();
        fromUpdate.setInventoryId(fromInventory.getInventoryId());
        fromUpdate.setQty(fromBefore - exist.getQty());
        inventoryMapper.updateById(fromUpdate);

        Inventory toInventory = inventoryMapper.selectOne(new QueryWrapper<Inventory>()
                .eq("warehouse_id", exist.getWarehouseId())
                .eq("location_id", exist.getToLocationId())
                .eq("goods_id", exist.getGoodsId())
                .eq("batch_no", exist.getBatchNo()));

        int toBefore;

        if (toInventory == null) {
            toBefore = 0;
            Inventory insert = new Inventory();
            insert.setWarehouseId(exist.getWarehouseId());
            insert.setLocationId(exist.getToLocationId());
            insert.setGoodsId(exist.getGoodsId());
            insert.setBatchNo(exist.getBatchNo());
            insert.setQty(exist.getQty());
            insert.setFrozenQty(0);
            inventoryMapper.insert(insert);
        } else {
            toBefore = toInventory.getQty();
            Inventory toUpdate = new Inventory();
            toUpdate.setInventoryId(toInventory.getInventoryId());
            toUpdate.setQty(toBefore + exist.getQty());
            inventoryMapper.updateById(toUpdate);
        }

        //写两条流水日志, 一个是移库之前的库位一个是移库之后的库位
        InventoryLog outLog = new InventoryLog();
        outLog.setBizType(4);
        outLog.setBizNo(exist.getMoveNo());
        outLog.setWarehouseId(exist.getWarehouseId());
        outLog.setLocationId(exist.getFromLocationId());
        outLog.setGoodsId(exist.getGoodsId());
        outLog.setBatchNo(exist.getBatchNo());
        outLog.setBeforeQty(fromBefore);
        outLog.setChangeQty(-exist.getQty());
        outLog.setAfterQty(fromBefore - exist.getQty());
        inventoryLogMapper.insert(outLog);

        InventoryLog inLog = new InventoryLog();
        inLog.setBizType(4);
        inLog.setBizNo(exist.getMoveNo());
        inLog.setWarehouseId(exist.getWarehouseId());
        inLog.setLocationId(exist.getToLocationId());
        inLog.setGoodsId(exist.getGoodsId());
        inLog.setBatchNo(exist.getBatchNo());
        inLog.setBeforeQty(toBefore);
        inLog.setChangeQty(exist.getQty());
        inLog.setAfterQty(toBefore + exist.getQty());
        inventoryLogMapper.insert(inLog);

        return updateStatus(moveId, 1);
    }

    /**
     * 取消(待移库 0 → 已取消 2)
     * @param moveId 移库单ID
     * @return 是否取消成功
     */
    @Override
    public int cancelMove(Long moveId) {
        StockMove exist = stockMoveMapper.selectById(moveId);
        if (exist == null) {
            throw new RuntimeException("移库单不存在");
        }
        if (exist.getStatus() != 0) {
            throw new RuntimeException("只有待移库状态的移库单才能取消");
        }

        return updateStatus(moveId, 2);
    }

    /**
     * 校验移库单(新增/修改共用)
     */
    private void checkStockMove(StockMove stockMove) {
        //校验1: 仓库必须存在
        if (stockMove.getWarehouseId() == null) {
            throw new RuntimeException("仓库不能为空");
        }
        Warehouse warehouse = warehouseMapper.selectById(stockMove.getWarehouseId());
        if (warehouse == null) {
            throw new RuntimeException("仓库不存在, 请重新选择");
        }

        //校验2: 商品必须选择且存在
        if (stockMove.getGoodsId() == null) {
            throw new RuntimeException("商品不能为空");
        }
        Goods goods = goodsMapper.selectById(stockMove.getGoodsId());
        if (goods == null) {
            throw new RuntimeException("商品不存在, 请重新选择");
        }

        //校验3: 源/目标库位必选, 且都必须挂靠在所选仓库下(库位→库区→仓库 逐级上溯)
        if (stockMove.getFromLocationId() == null) {
            throw new RuntimeException("源库位不能为空");
        }
        Location fromLocation = checkLocationBelong(stockMove.getFromLocationId(), stockMove.getWarehouseId());
        if (stockMove.getToLocationId() == null) {
            throw new RuntimeException("目标库位不能为空");
        }
        checkLocationBelong(stockMove.getToLocationId(), stockMove.getWarehouseId());

        //校验4: 源库位与目标库位不能相同(同库位自转无业务意义)
        if (stockMove.getFromLocationId().equals(stockMove.getToLocationId())) {
            throw new RuntimeException("源库位与目标库位不能相同");
        }

        //校验5: 数量必填且为正整数
        if (stockMove.getQty() == null || stockMove.getQty() <= 0) {
            throw new RuntimeException("商品'" + goods.getGoodsName() + "'的移库数量必须大于0");
        }

        //校验6: 批次号规范化(移库的源维度来自真实库存记录, 批次跟随所选维度, 无批次商品存空串)
        stockMove.setBatchNo(stockMove.getBatchNo() == null ? "" : stockMove.getBatchNo().trim());

        //校验7: 源维度库存兜底校验(前端本就从库存分布中选择, 此处防止绕过前端直接调接口)
        checkFromInventory(stockMove.getWarehouseId(), stockMove.getFromLocationId(),
                stockMove.getGoodsId(), stockMove.getBatchNo(), goods.getGoodsName(), fromLocation.getLocationCode(), stockMove.getQty());
    }

    /**
     * 校验并返回源维度库存记录: 按"仓库+源库位+商品+批次"四维度查库存,
     * 维度不存在或可用库存(= qty - frozen_qty)不足直接拦截(报错文案带商品名/库位编码),
     * 供录单校验与执行移库共用; 被冻结的部分不允许移出
     */
    private Inventory checkFromInventory(Long warehouseId, Long fromLocationId, Long goodsId,
                                         String batchNo, String goodsName, String locationCode, int moveQty) {
        Inventory inventory = inventoryMapper.selectOne(new QueryWrapper<Inventory>()
                .eq("warehouse_id", warehouseId)
                .eq("location_id", fromLocationId)
                .eq("goods_id", goodsId)
                .eq("batch_no", batchNo));
        if (inventory == null) {
            String batchDesc = batchNo == null || batchNo.isEmpty()
                    ? "空批次" : "批次'" + batchNo + "'";
            throw new RuntimeException("商品'" + goodsName + "'在库位'" + locationCode
                    + "'的" + batchDesc + "库存不存在, 无法移库");
        }
        int availableQty = inventory.getQty() - inventory.getFrozenQty();
        if (availableQty < moveQty) {
            throw new RuntimeException("商品'" + goodsName + "'可用库存不足"
                    + "(在库" + inventory.getQty() + ", 冻结" + inventory.getFrozenQty()
                    + ", 可用" + availableQty + "), 本次移库" + moveQty);
        }
        return inventory;
    }

    /**
     * 校验库位存在且属于指定仓库(库位→库区→仓库 逐级上溯), 校验通过返回库位对象, 供录单校验与执行移库前复核共用
     */
    private Location checkLocationBelong(Long locationId, Long warehouseId) {
        Location location = locationMapper.selectById(locationId);
        if (location == null) {
            throw new RuntimeException("库位不存在, 请重新选择");
        }
        Area area = areaMapper.selectById(location.getAreaId());
        if (area == null || !area.getWarehouseId().equals(warehouseId)) {
            throw new RuntimeException("库位'" + location.getLocationCode() + "'不属于所选仓库");
        }
        return location;
    }

    /**
     * 生成移库单号: YK + yyyyMMdd + 4位流水
     * 取当天前缀下的最大单号解析尾号+1; 并发撞号由数据库唯一索引 uk_move_no 兜底拦截
     */
    private String generateMoveNo() {
        String prefix = "YK" + new SimpleDateFormat("yyyyMMdd").format(new Date());
        String maxNo = stockMoveMapper.selectStockMoveMaxNo(prefix);
        int seq = 1;
        if (maxNo != null && maxNo.length() > prefix.length()) {
            seq = Integer.parseInt(maxNo.substring(prefix.length())) + 1;
        }
        return prefix + String.format("%04d", seq);
    }

    /**
     * 按主键把单据状态更新为指定值(只更新 status 一个字段)
     */
    private int updateStatus(Long moveId, Integer status) {
        StockMove update = new StockMove();
        update.setMoveId(moveId);
        update.setStatus(status);
        return stockMoveMapper.updateById(update);
    }
}