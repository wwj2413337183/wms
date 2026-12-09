package com.fast.wms.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fast.system.utils.SecurityUtils;
import com.fast.wms.domain.Area;
import com.fast.wms.domain.Goods;
import com.fast.wms.domain.Inventory;
import com.fast.wms.domain.InventoryLog;
import com.fast.wms.domain.Location;
import com.fast.wms.domain.StockOut;
import com.fast.wms.domain.StockOutItem;
import com.fast.wms.domain.Warehouse;
import com.fast.wms.mapper.AreaMapper;
import com.fast.wms.mapper.CustomerMapper;
import com.fast.wms.mapper.GoodsMapper;
import com.fast.wms.mapper.InventoryLogMapper;
import com.fast.wms.mapper.InventoryMapper;
import com.fast.wms.mapper.LocationMapper;
import com.fast.wms.mapper.StockOutItemMapper;
import com.fast.wms.mapper.StockOutMapper;
import com.fast.wms.mapper.WarehouseMapper;
import com.fast.wms.service.IStockOutService;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;

/**
 * 出库单 业务处理类
 *
 * 状态机守护与入库单同一套模式: 每个流转方法先查出单据校验当前状态, 不满足前置状态直接抛异常拦截,
 * 保证单据只能沿 0草稿 → 1待审核 → 2已审核 → 3已出库 走到底(或中途 4取消)。
 *
 * 与入库的本质差异在执行环节: 入库是"查不到就新建、原数量累加", 出库必须先强校验
 * "该库位该批次该商品存在且可用库存(= qty - frozen_qty)足够", 任一明细不满足则整单拦截回滚。
 */
@Service
public class StockOutServiceImpl implements IStockOutService {
    @Resource
    private StockOutMapper stockOutMapper;
    @Resource
    private StockOutItemMapper stockOutItemMapper;
    //校验主单的仓库/客户, 以及明细的商品/库位时直查这些基础数据表
    @Resource
    private WarehouseMapper warehouseMapper;
    @Resource
    private CustomerMapper customerMapper;
    @Resource
    private GoodsMapper goodsMapper;
    @Resource
    private LocationMapper locationMapper;
    //库位归属校验要上溯一层: 库位→库区→仓库
    @Resource
    private AreaMapper areaMapper;
    //执行出库时扣库存与写流水
    @Resource
    private InventoryMapper inventoryMapper;
    @Resource
    private InventoryLogMapper inventoryLogMapper;

    /**
     * 分页查询出库单列表
     */
    @Override
    public Page<StockOut> selectStockOutList(Page<StockOut> page, StockOut stockOut) {
        return stockOutMapper.selectStockOutList(page, stockOut);
    }

    /**
     * 根据出库单ID查询出库单详情(主单联表带出名称 + 全部明细)
     */
    @Override
    public StockOut selectStockOutByStockOutId(Long stockOutId) {
        StockOut stockOut = stockOutMapper.selectStockOutByStockOutId(stockOutId);
        if (stockOut != null) {
            stockOut.setItemList(stockOutItemMapper.selectItemsByStockOutId(stockOutId));
        }
        return stockOut;
    }

    /**
     * 新增出库单(保存为草稿)
     * 主子表两次以上的写操作, @Transactional 保证"主单+全部明细"要么全插入要么全回滚
     */
    @Override
    @Transactional
    public int insertStockOut(StockOut stockOut) {
        /*
         * 第一步: 校验主单与明细(出库类型/客户/仓库/商品/库位/数量),
         * 返回按明细汇总出的总数量, 不信任前端传的 totalQty
         */
        int totalQty = checkStockOut(stockOut);

        //第二步: 生成单号 + 填充制单人与初始状态
        stockOut.setStockOutNo(generateStockOutNo());
        stockOut.setTotalQty(totalQty);
        stockOut.setStatus(0);
        stockOut.setCreateBy(SecurityUtils.getLoginUser().getUsername());

        //第三步: 插入主单(自增主键自动回填到 stockOutId)
        int rows = stockOutMapper.insert(stockOut);

        //第四步: 回填外键后逐条插入明细
        for (StockOutItem item : stockOut.getItemList()) {
            item.setItemId(null);
            item.setStockOutId(stockOut.getStockOutId());
            stockOutItemMapper.insert(item);
        }
        return rows;
    }

    /**
     * 修改出库单(仅草稿可改)
     * 明细采用"先删旧再插新"的整体替换策略, 与主单更新同事务
     */
    @Override
    @Transactional
    public int updateStockOut(StockOut stockOut) {
        StockOut exist = stockOutMapper.selectById(stockOut.getStockOutId());
        if (exist == null) {
            throw new RuntimeException("出库单不存在");
        }
        if (exist.getStatus() != 0) {
            throw new RuntimeException("只有草稿状态的出库单才能修改");
        }

        //重新走一遍完整校验(和新增同一套逻辑)
        int totalQty = checkStockOut(stockOut);

        //单号/制单人/状态保持原值, 不随修改变化
        stockOut.setStockOutNo(exist.getStockOutNo());
        stockOut.setCreateBy(exist.getCreateBy());
        stockOut.setStatus(0);
        stockOut.setTotalQty(totalQty);
        int rows = stockOutMapper.updateById(stockOut);

        //明细整体替换: 先删全部旧明细, 再插入新明细
        stockOutItemMapper.deleteByStockOutId(stockOut.getStockOutId());
        for (StockOutItem item : stockOut.getItemList()) {
            item.setItemId(null);
            item.setStockOutId(stockOut.getStockOutId());
            stockOutItemMapper.insert(item);
        }
        return rows;
    }

    /**
     * 删除出库单(仅草稿可删, 主子表同删)
     */
    @Override
    @Transactional
    public int deleteStockOutByStockOutIds(Long[] stockOutIds) {
        int rows = 0;
        for (Long stockOutId : stockOutIds) {
            StockOut exist = stockOutMapper.selectById(stockOutId);
            if (exist == null) {
                continue;
            }
            if (exist.getStatus() != 0) {
                throw new RuntimeException("出库单'" + exist.getStockOutNo() + "'不是草稿状态, 不能删除");
            }
            stockOutItemMapper.deleteByStockOutId(stockOutId);
            rows += stockOutMapper.deleteById(stockOutId);
        }
        return rows;
    }

    /**
     * 提交审核: 草稿(0) → 待审核(1)
     */
    @Override
    public int submitStockOut(Long stockOutId) {
        StockOut exist = stockOutMapper.selectById(stockOutId);
        if (exist == null) {
            throw new RuntimeException("出库单不存在");
        }
        if (exist.getStatus() != 0) {
            throw new RuntimeException("只有草稿状态的出库单才能提交审核");
        }
        return updateStatus(stockOutId, 1);
    }

    /**
     * 审核通过: 待审核(1) → 已审核(2), 审核通过后明细锁定, 只能执行出库
     */
    @Override
    public int auditStockOut(Long stockOutId) {
        StockOut exist = stockOutMapper.selectById(stockOutId);
        if (exist == null) {
            throw new RuntimeException("出库单不存在");
        }
        if (exist.getStatus() != 1) {
            throw new RuntimeException("只有待审核状态的出库单才能审核");
        }
        return updateStatus(stockOutId, 2);
    }

    /**
     * 驳回: 待审核(1) → 草稿(0), 退回制单人修改后可再次提交
     */
    @Override
    public int rejectStockOut(Long stockOutId) {
        StockOut exist = stockOutMapper.selectById(stockOutId);
        if (exist == null) {
            throw new RuntimeException("出库单不存在");
        }
        if (exist.getStatus() != 1) {
            throw new RuntimeException("只有待审核状态的出库单才能驳回");
        }
        return updateStatus(stockOutId, 0);
    }

    /**
     * 取消: 草稿(0)/待审核(1) → 已取消(4), 终态
     */
    @Override
    public int cancelStockOut(Long stockOutId) {
        StockOut exist = stockOutMapper.selectById(stockOutId);
        if (exist == null) {
            throw new RuntimeException("出库单不存在");
        }
        if (exist.getStatus() != 0 && exist.getStatus() != 1) {
            throw new RuntimeException("只有草稿或待审核状态的出库单才能取消");
        }
        return updateStatus(stockOutId, 4);
    }

    /**
     * 执行出库: 已审核(2) → 已出库(3)
     *
     * 逐条明细处理: 重新校验库位归属 → 按"仓库+库位+商品+批次"维度强校验可用库存 →
     * 扣减库存(扣到 0 保留记录) → 写一条负数库存流水。
     * 库存扣减与流水写入必须在同一事务: 任何一条明细校验失败或扣减异常, 整单执行全部回滚, 库存不留半笔账。
     * 同一事务内逐行处理, 同单多行命中同一库存维度时读到的已是前一行扣减后的值, 天然不会超扣。
     */
    @Override
    @Transactional
    public int executeStockOut(Long stockOutId) {
        StockOut exist = stockOutMapper.selectById(stockOutId);
        if (exist == null) {
            throw new RuntimeException("出库单不存在");
        }
        if (exist.getStatus() != 2) {
            throw new RuntimeException("只有已审核状态的出库单才能执行出库");
        }
        List<StockOutItem> items = stockOutItemMapper.selectItemsByStockOutId(stockOutId);
        if (items == null || items.isEmpty()) {
            throw new RuntimeException("出库单明细为空, 无法执行");
        }

        for (StockOutItem item : items) {
            //第一步: 重新校验库位归属(防止录单到执行期间库位被删或改挂)
            checkLocationBelong(item.getLocationId(), exist.getWarehouseId());

            //批次号兜底为空串, 与 inventory 表"无批次存空串"的约定一致
            String batchNo = item.getBatchNo() == null ? "" : item.getBatchNo().trim();

            /*
             * 第二步: 按"仓库+库位+商品+批次"四维度查库存记录
             * 查不到 → 该维度根本没有库存; 查到了还要校验可用库存(= qty - frozen_qty)是否足够,
             * 被冻结的部分不允许出库。任一不满足直接抛异常, 整单拦截。
             */
            Inventory inventory = inventoryMapper.selectOne(new QueryWrapper<Inventory>()
                    .eq("warehouse_id", exist.getWarehouseId())
                    .eq("location_id", item.getLocationId())
                    .eq("goods_id", item.getGoodsId())
                    .eq("batch_no", batchNo));
            if (inventory == null) {
                throw new RuntimeException("商品'" + item.getGoodsName() + "'在拣货库位上无该批次的库存, 无法出库");
            }
            int beforeQty = inventory.getQty();
            int availableQty = beforeQty - inventory.getFrozenQty();
            if (availableQty < item.getQty()) {
                throw new RuntimeException("商品'" + item.getGoodsName() + "'可用库存不足"
                        + "(在库" + beforeQty + ", 冻结" + inventory.getFrozenQty()
                        + ", 可用" + availableQty + "), 本次出库" + item.getQty());
            }

            //第三步: 扣减库存(扣到 0 保留记录不删除, 与库存分布展示口径一致)
            Inventory update = new Inventory();
            update.setInventoryId(inventory.getInventoryId());
            update.setQty(beforeQty - item.getQty());
            inventoryMapper.updateById(update);

            //第四步: 写库存流水(变动前 + 负数变动量 + 变动后, 全程留痕)
            InventoryLog log = new InventoryLog();
            log.setBizType(2);
            log.setBizNo(exist.getStockOutNo());
            log.setWarehouseId(exist.getWarehouseId());
            log.setLocationId(item.getLocationId());
            log.setGoodsId(item.getGoodsId());
            log.setBatchNo(batchNo);
            log.setBeforeQty(beforeQty);
            log.setChangeQty(-item.getQty());
            log.setAfterQty(beforeQty - item.getQty());
            inventoryLogMapper.insert(log);
        }

        //第五步: 全部明细出库成功, 单据置为终态"已出库"
        return updateStatus(stockOutId, 3);
    }

    /**
     * 校验出库单主单与全部明细(新增/修改共用), 返回明细数量汇总
     */
    private int checkStockOut(StockOut stockOut) {
        //校验1: 出库类型必填
        if (stockOut.getOutType() == null) {
            throw new RuntimeException("出库类型不能为空");
        }

        //校验2: 仓库必须存在
        if (stockOut.getWarehouseId() == null) {
            throw new RuntimeException("仓库不能为空");
        }
        Warehouse warehouse = warehouseMapper.selectById(stockOut.getWarehouseId());
        if (warehouse == null) {
            throw new RuntimeException("仓库不存在, 请重新选择");
        }

        /*
         * 校验3: 按类型校验客户
         * 销售出库必须挂客户, 调拨/报废/其他出库没有客户(强制置空防误传)
         */
        if (stockOut.getOutType() == 1) {
            if (stockOut.getCustomerId() == null) {
                throw new RuntimeException("销售出库必须选择客户");
            }
            if (customerMapper.selectById(stockOut.getCustomerId()) == null) {
                throw new RuntimeException("客户不存在, 请重新选择");
            }
        } else {
            stockOut.setCustomerId(null);
        }

        //校验4: 明细逐条校验并汇总数量
        List<StockOutItem> items = stockOut.getItemList();
        if (items == null || items.isEmpty()) {
            throw new RuntimeException("出库明细不能为空");
        }
        int totalQty = 0;
        for (StockOutItem item : items) {
            totalQty += checkStockOutItem(item, stockOut.getWarehouseId());
        }
        return totalQty;
    }

    /**
     * 校验单条明细, 返回该行数量
     */
    private int checkStockOutItem(StockOutItem item, Long warehouseId) {
        //商品必须选择且存在
        if (item.getGoodsId() == null) {
            throw new RuntimeException("存在未选择商品的明细行");
        }
        Goods goods = goodsMapper.selectById(item.getGoodsId());
        if (goods == null) {
            throw new RuntimeException("商品不存在, 请重新选择");
        }
        //数量必须大于0
        if (item.getQty() == null || item.getQty() <= 0) {
            throw new RuntimeException("商品'" + goods.getGoodsName() + "'的出库数量必须大于0");
        }
        //拣货库位必选, 且必须挂靠在主单仓库下
        if (item.getLocationId() == null) {
            throw new RuntimeException("商品'" + goods.getGoodsName() + "'未指定拣货库位");
        }
        checkLocationBelong(item.getLocationId(), warehouseId);
        //批次号去空格, 未填统一存空串(与库存表约定一致, 出库按空串维度扣"无批次"库存)
        item.setBatchNo(item.getBatchNo() == null ? "" : item.getBatchNo().trim());
        return item.getQty();
    }

    /**
     * 校验库位存在且属于指定仓库(库位→库区→仓库 逐级上溯), 供录单校验与执行出库前复核共用
     */
    private void checkLocationBelong(Long locationId, Long warehouseId) {
        Location location = locationMapper.selectById(locationId);
        if (location == null) {
            throw new RuntimeException("库位不存在, 请重新选择");
        }
        Area area = areaMapper.selectById(location.getAreaId());
        if (area == null || !area.getWarehouseId().equals(warehouseId)) {
            throw new RuntimeException("库位'" + location.getLocationCode() + "'不属于所选仓库");
        }
    }

    /**
     * 生成出库单号: CK + yyyyMMdd + 4位流水
     * 取当天前缀下的最大单号解析尾号+1; 并发撞号由数据库唯一索引 uk_stock_out_no 兜底拦截
     */
    private String generateStockOutNo() {
        String prefix = "CK" + new SimpleDateFormat("yyyyMMdd").format(new Date());
        String maxNo = stockOutMapper.selectStockOutMaxNo(prefix);
        int seq = 1;
        if (maxNo != null && maxNo.length() > prefix.length()) {
            seq = Integer.parseInt(maxNo.substring(prefix.length())) + 1;
        }
        return prefix + String.format("%04d", seq);
    }

    /**
     * 按主键把单据状态更新为指定值(只更新 status 一个字段)
     */
    private int updateStatus(Long stockOutId, Integer status) {
        StockOut update = new StockOut();
        update.setStockOutId(stockOutId);
        update.setStatus(status);
        return stockOutMapper.updateById(update);
    }
}