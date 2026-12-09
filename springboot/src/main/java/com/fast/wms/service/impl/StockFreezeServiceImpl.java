package com.fast.wms.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fast.system.utils.SecurityUtils;
import com.fast.wms.domain.*;
import com.fast.wms.mapper.*;
import com.fast.wms.service.IStockFreezeService;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.text.SimpleDateFormat;
import java.util.Date;

/**
 * 库存冻结记录 业务实现
 */
@Service
public class StockFreezeServiceImpl implements IStockFreezeService {
    @Resource
    private StockFreezeMapper stockFreezeMapper;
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
    //冻结/解冻时增减库存冻结数量
    @Resource
    private InventoryMapper inventoryMapper;

    /**
     * 分页查询冻结记录列表
     * @param page 分页对象
     * @param stockFreeze 查询参数(单号/状态/仓库/商品关键词/时间段)
     * @return 分页结果
     */
    @Override
    public Page<StockFreeze> selectStockFreezeList(Page<StockFreeze> page, StockFreeze stockFreeze) {
        return stockFreezeMapper.selectStockFreezeList(page, stockFreeze);
    }

    /**
     * 根据冻结单ID查询冻结记录详情
     * @param freezeId 冻结单ID
     * @return 冻结记录(联表带出名称编码)
     */
    @Override
    public StockFreeze selectStockFreezeByFreezeId(Long freezeId) {
        return stockFreezeMapper.selectStockFreezeByFreezeId(freezeId);
    }

    /**
     * 登记冻结(即时生效): 校验维度库存与可用量后, 同事务插入冻结记录并累加 inventory.frozen_qty
     * @param stockFreeze 冻结记录(单号由后端生成)
     * @return 是否冻结成功
     */
    @Override
    @Transactional
    public int insertStockFreeze(StockFreeze stockFreeze) {
        //校验单据
        Inventory inventory = checkStockFreeze(stockFreeze);

        //累加维度库存的冻结数量
        Inventory invUpdate = new Inventory();
        invUpdate.setInventoryId(inventory.getInventoryId());
        invUpdate.setFrozenQty(inventory.getFrozenQty() + stockFreeze.getQty());
        inventoryMapper.updateById(invUpdate);

        //生成单号并且填充冻结人还有初始状态
        stockFreeze.setFreezeNo(generateFreezeNo());
        stockFreeze.setStatus(0);
        stockFreeze.setUnfreezeQty(0);
        stockFreeze.setCreateBy(SecurityUtils.getLoginUser().getUsername());

        //插入冻结记录
        return stockFreezeMapper.insert(stockFreeze);
    }

    /**
     * 解冻(可多次部分解冻): 校验剩余冻结量后, 同事务扣减 inventory.frozen_qty 并累计 unfreeze_qty,
     * 累计解冻等于冻结数量时状态翻为已解冻
     * @param freezeId 冻结单ID
     * @param thisUnfreezeQty 本次解冻数量
     * @return 是否解冻成功
     */
    @Override
    @Transactional
    public int unfreezeStockFreeze(Long freezeId, Integer thisUnfreezeQty) {
        StockFreeze exist = stockFreezeMapper.selectStockFreezeByFreezeId(freezeId);
        if (exist == null) {
            throw new RuntimeException("冻结单不存在");
        }
        if (exist.getStatus() != 0) {
            throw new RuntimeException("冻结单" + exist.getFreezeNo() +  "已冻结, 不能再次解冻");
        }
        if (thisUnfreezeQty == null || thisUnfreezeQty <= 0) {
            throw new RuntimeException("解冻数量必须大于0");
        }
        int remainQty = exist.getQty() - exist.getUnfreezeQty();
        if (thisUnfreezeQty > remainQty) {
            throw new RuntimeException("商品'" + exist.getGoodsName() + "'解冻数量不能超过剩余冻结量"
                    + "(冻结" + exist.getQty() + ", 已解冻" + exist.getUnfreezeQty() + ", 剩余" + remainQty + ")");
        }

        //查维度库存, 校验当前冻结数量足够后扣减(正常必然足够, 防数据异常时兜底拦截)
        Inventory inventory = inventoryMapper.selectOne(new QueryWrapper<Inventory>()
                .eq("warehouse_id", exist.getWarehouseId())
                .eq("location_id", exist.getLocationId())
                .eq("goods_id", exist.getGoodsId())
                .eq("batch_no", exist.getBatchNo()));
        if (inventory == null || inventory.getFrozenQty() < thisUnfreezeQty) {
            throw new RuntimeException("冻结单'" + exist.getFreezeNo() + "'对应库存维度的冻结数量异常(当前冻结"
                    + (inventory == null ? 0 : inventory.getFrozenQty()) + "), 无法解冻");
        }
        Inventory invUpdate = new Inventory();
        invUpdate.setInventoryId(inventory.getInventoryId());
        invUpdate.setFrozenQty(inventory.getFrozenQty() - thisUnfreezeQty);
        inventoryMapper.updateById(invUpdate);

        // 累计解冻数量 + 记录最后一次解冻人与时间, 累计等于冻结数量时状态翻为已解冻
        StockFreeze update = new StockFreeze();
        update.setFreezeId(freezeId);
        update.setUnfreezeQty(exist.getUnfreezeQty() + thisUnfreezeQty);
        update.setUnfreezeBy(SecurityUtils.getLoginUser().getUsername());
        update.setUnfreezeTime(new Date());
        if (update.getUnfreezeQty().equals(exist.getQty())) {
            update.setStatus(1);
        }

        return stockFreezeMapper.updateById(update);
    }

    /**
     * 校验冻结登记并返回维度库存记录
     */
    private Inventory checkStockFreeze(StockFreeze stockFreeze) {
        //校验1: 仓库必须存在
        if (stockFreeze.getWarehouseId() == null) {
            throw new RuntimeException("仓库不能为空");
        }
        Warehouse warehouse = warehouseMapper.selectById(stockFreeze.getWarehouseId());
        if (warehouse == null) {
            throw new RuntimeException("仓库不存在, 请重新选择");
        }

        //校验2: 商品必须选择且存在
        if (stockFreeze.getGoodsId() == null) {
            throw new RuntimeException("商品不能为空");
        }
        Goods goods = goodsMapper.selectById(stockFreeze.getGoodsId());
        if (goods == null) {
            throw new RuntimeException("商品不存在, 请重新选择");
        }

        //校验3: 库位必选, 且必须挂靠在所选仓库下(库位→库区→仓库 逐级上溯)
        if (stockFreeze.getLocationId() == null) {
            throw new RuntimeException("库位不能为空");
        }
        Location location = checkLocationBelong(stockFreeze.getLocationId(), stockFreeze.getWarehouseId());

        //校验4: 冻结类型必须为 1质量存疑/2客诉/3待报废/4其他
        if (stockFreeze.getFreezeType() == null || stockFreeze.getFreezeType() < 1 || stockFreeze.getFreezeType() > 4) {
            throw new RuntimeException("冻结类型不合法");
        }

        //校验5: 数量必填且为正整数
        if (stockFreeze.getQty() == null || stockFreeze.getQty() <= 0) {
            throw new RuntimeException("商品'" + goods.getGoodsName() + "'的冻结数量必须大于0");
        }

        //校验6: 批次号规范化(冻结的维度来自真实库存记录, 批次跟随所选维度, 无批次商品存空串)
        stockFreeze.setBatchNo(stockFreeze.getBatchNo() == null ? "" : stockFreeze.getBatchNo().trim());

        //校验7: 维度库存兜底校验(前端本就从库存分布中选择, 此处防止绕过前端直接调接口)
        return checkInventoryDim(stockFreeze.getWarehouseId(), stockFreeze.getLocationId(),
                stockFreeze.getGoodsId(), stockFreeze.getBatchNo(), goods.getGoodsName(), location.getLocationCode(), stockFreeze.getQty());
    }

    /**
     * 校验并返回维度库存记录: 按"仓库+库位+商品+批次"四维度查库存,
     * 维度不存在或可用库存(= qty - frozen_qty)不足以覆盖冻结数量时拦截(报错文案带商品名/库位编码)
     */
    private Inventory checkInventoryDim(Long warehouseId, Long locationId, Long goodsId,
                                        String batchNo, String goodsName, String locationCode, int freezeQty) {
        Inventory inventory = inventoryMapper.selectOne(new QueryWrapper<Inventory>()
                .eq("warehouse_id", warehouseId)
                .eq("location_id", locationId)
                .eq("goods_id", goodsId)
                .eq("batch_no", batchNo));
        if (inventory == null) {
            String batchDesc = batchNo == null || batchNo.isEmpty()
                    ? "空批次" : "批次'" + batchNo + "'";
            throw new RuntimeException("商品'" + goodsName + "'在库位'" + locationCode
                    + "'的" + batchDesc + "库存不存在, 无法冻结");
        }
        int availableQty = inventory.getQty() - inventory.getFrozenQty();
        if (availableQty < freezeQty) {
            throw new RuntimeException("商品'" + goodsName + "'可用库存不足以冻结"
                    + "(在库" + inventory.getQty() + ", 已冻结" + inventory.getFrozenQty()
                    + ", 可用" + availableQty + "), 本次冻结" + freezeQty);
        }
        return inventory;
    }

    /**
     * 校验库位存在且属于指定仓库(库位→库区→仓库 逐级上溯), 校验通过返回库位对象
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
     * 生成冻结单号: DJ + yyyyMMdd + 4位流水
     * 取当天前缀下的最大单号解析尾号+1; 并发撞号由数据库唯一索引 uk_freeze_no 兜底拦截
     */
    private String generateFreezeNo() {
        String prefix = "DJ" + new SimpleDateFormat("yyyyMMdd").format(new Date());
        String maxNo = stockFreezeMapper.selectStockFreezeMaxNo(prefix);
        int seq = 1;
        if (maxNo != null && maxNo.length() > prefix.length()) {
            seq = Integer.parseInt(maxNo.substring(prefix.length())) + 1;
        }
        return prefix + String.format("%04d", seq);
    }
}