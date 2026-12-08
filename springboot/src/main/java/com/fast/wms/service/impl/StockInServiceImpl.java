package com.fast.wms.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fast.system.utils.SecurityUtils;
import com.fast.wms.domain.*;
import com.fast.wms.mapper.*;
import com.fast.wms.service.IStockInService;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;

/**
 * 入库单 业务实现
 */
@Service
public class StockInServiceImpl implements IStockInService {
    @Resource
    private StockInMapper stockInMapper;
    @Resource
    private StockInItemMapper stockInItemMapper;
    //校验主单的仓库/往来对象, 以及明细的商品/库位时直查这些基础数据表
    @Resource
    private WarehouseMapper warehouseMapper;
    @Resource
    private SupplierMapper supplierMapper;
    @Resource
    private CustomerMapper customerMapper;
    @Resource
    private GoodsMapper goodsMapper;
    @Resource
    private LocationMapper locationMapper;
    //库位归属校验要上溯一层: 库位→库区→仓库
    @Resource
    private AreaMapper areaMapper;
    //执行入库时写库存与流水
    @Resource
    private InventoryMapper inventoryMapper;
    @Resource
    private InventoryLogMapper inventoryLogMapper;

    /**
     * 分页查询入库单列表
     * @param page 分页对象
     * @param stockIn 查询参数(单号/类型/状态/仓库/时间段)
     * @return 分页结果
     */
    @Override
    public Page<StockIn> selectStockInList(Page<StockIn> page, StockIn stockIn) {
        return stockInMapper.selectStockInList(page, stockIn);
    }

    /**
     * 根据入库单ID查询入库单详情(主单 + 全部明细)
     * @param stockInId 入库单ID
     * @return 入库单(含 itemList)
     */
    @Override
    public StockIn selectStockInByStockInId(Long stockInId) {
        StockIn stockIn = stockInMapper.selectStockInByStockInId(stockInId);
        stockIn.setItemList(stockInItemMapper.selectItemsByStockInId(stockInId));
        return stockIn;
    }

    /**
     * 新增入库单(草稿)
     * @param stockIn 主单 + 明细列表
     * @return 是否新增成功
     */
    @Override
    @Transactional
    public int insertStockIn(StockIn stockIn) {
        //校验主单与明细
        int totalQty = checkStockIn(stockIn);

        //生成入库单号
        String prefix = "RK" + new SimpleDateFormat("yyyyMMdd").format(new Date());
        String maxNo = stockInMapper.selectStockInMaxNo(prefix);
        int seq = 1;
        if (maxNo != null && maxNo.length() > prefix.length()) {
            seq = Integer.parseInt(maxNo.substring(prefix.length()) + 1);
        }
        String No = prefix + String.format("%04d", seq);

        stockIn.setStockInNo(No);
        stockIn.setTotalQty(totalQty);
        stockIn.setStatus(0);
        stockIn.setCreateBy(SecurityUtils.getLoginUser().getUsername());

        //插入信息到主表
        int rows = stockInMapper.insert(stockIn);

        //拿到主表的主键后逐条插入明细
        for (StockInItem item : stockIn.getItemList()) {
            item.setItemId(null);
            item.setStockInId(stockIn.getStockInId());
            stockInItemMapper.insert(item);
        }

        return rows;
    }

    /**
     * 修改入库单(仅草稿状态可改, 明细整体替换)
     * @param stockIn 主单 + 明细列表
     * @return 是否修改成功
     */
    @Override
    @Transactional
    public int updateStockIn(StockIn stockIn) {
        StockIn exist = stockInMapper.selectById(stockIn.getStockInId());
        if (exist == null) {
            throw new RuntimeException("入库单不存在");
        }
        if (exist.getStatus() != 0) {
            throw new RuntimeException("只有草稿状态的入库单才能修改");
        }

        //完整校验
        int totalQty = checkStockIn(stockIn);

        stockIn.setStockInNo(stockIn.getStockInNo());
        stockIn.setTotalQty(totalQty);
        stockIn.setStatus(0);
        stockIn.setCreateBy(SecurityUtils.getLoginUser().getUsername());
        int rows = stockInMapper.updateById(stockIn);

        //明细整体替换一下, 先删除后插入
        stockInItemMapper.deleteByStockInId(stockIn.getStockInId());
        for (StockInItem item : stockIn.getItemList()) {
            item.setItemId(null);
            item.setStockInId(stockIn.getStockInId());
            stockInItemMapper.insert(item);
        }

        return rows;
    }

    /**
     * 删除入库单(仅草稿状态可删, 主子表同删)
     * @param stockInIds 入库单ID数组
     * @return 删除的行数
     */
    @Override
    @Transactional
    public int deleteStockInByStockInIds(Long[] stockInIds) {
        int rows = 0;
        for (Long stockInId : stockInIds) {
            StockIn exist = stockInMapper.selectById(stockInId);
            if (exist == null) {
                continue;
            }
            if (exist.getStatus() != 0) {
                throw new RuntimeException("入库单" + exist.getStockInNo() + "不是草稿状态, 不能删除");
            }
            stockInItemMapper.deleteByStockInId(stockInId);
            rows += stockInMapper.deleteById(stockInId);
        }

        return rows;
    }

    /**
     * 提交审核(草稿 0 → 待审核 1)
     * @param stockInId 入库单ID
     * @return 是否提交成功
     */
    @Override
    public int submitStockIn(Long stockInId) {
        StockIn exist = stockInMapper.selectById(stockInId);
        if (exist == null) {
            throw new RuntimeException("入库单不存在");
        }
        if (exist.getStatus() != 0) {
            throw new RuntimeException("只有草稿状态的入库单才能提交审核");
        }
        return updateStatus(stockInId, 1);
    }

    /**
     * 审核通过(待审核 1 → 已审核 2)
     * @param stockInId 入库单ID
     * @return 是否审核成功
     */
    @Override
    public int auditStockIn(Long stockInId) {
        StockIn exist = stockInMapper.selectById(stockInId);
        if (exist == null) {
            throw new RuntimeException("入库单不存在");
        }
        if (exist.getStatus() != 1) {
            throw new RuntimeException("只有待审核状态的入库单才能审核");
        }
        return updateStatus(stockInId, 2);
    }

    /**
     * 驳回(待审核 1 → 草稿 0)
     * @param stockInId 入库单ID
     * @return 是否驳回成功
     */
    @Override
    public int rejectStockIn(Long stockInId) {
        StockIn exist = stockInMapper.selectById(stockInId);
        if (exist == null) {
            throw new RuntimeException("入库单不存在");
        }
        if (exist.getStatus() != 1) {
            throw new RuntimeException("只有待审核状态的入库单才能驳回");
        }
        return updateStatus(stockInId, 0);
    }

    /**
     * 取消(草稿/待审核 → 已取消 4)
     * @param stockInId 入库单ID
     * @return 是否取消成功
     */
    @Override
    public int cancelStockIn(Long stockInId) {
        StockIn exist = stockInMapper.selectById(stockInId);
        if (exist == null) {
            throw new RuntimeException("入库单不存在");
        }
        if (exist.getStatus() != 0 && exist.getStatus() != 1) {
            throw new RuntimeException("只有草稿或待审核状态的入库单才能驳回");
        }
        return updateStatus(stockInId, 4);
    }

    /**
     * 执行入库(已审核 2 → 已入库 3): 逐明细累加库存并写库存流水
     * @param stockInId 入库单ID
     * @return 是否执行成功
     */
    @Override
    @Transactional
    public int executeStockIn(Long stockInId) {
        StockIn exist = stockInMapper.selectById(stockInId);
        if (exist == null) {
            throw new RuntimeException("入库单不存在");
        }
        if (exist.getStatus() != 2) {
            throw new RuntimeException("只有已审核状态的入库单才能执行入库");
        }
        List<StockInItem> items = stockInItemMapper.selectItemsByStockInId(stockInId);
        if (items == null || items.isEmpty()) {
            throw new RuntimeException("入库单明细为空, 无法执行");
        }

        for (StockInItem item : items) {
            //批次号兜底为空字符串
            String batchNo = item.getBatchNo() == null ? "" : item.getBatchNo().trim();

            //查一下该维度是否已经有库存记录
            Inventory inventory = inventoryMapper.selectOne(new QueryWrapper<Inventory>()
                    .eq("warehouse_id", exist.getWarehouseId())
                    .eq("location_id", item.getLocationId())
                    .eq("goods_id", item.getGoodsId())
                    .eq("batch_no", batchNo));
            int beforeQty = 0;

            if (inventory == null) {
                Inventory insert = new Inventory();
                insert.setWarehouseId(exist.getWarehouseId());
                insert.setLocationId(item.getLocationId());
                insert.setGoodsId(item.getGoodsId());
                insert.setBatchNo(batchNo);
                insert.setQty(item.getQty());
                insert.setFrozenQty(0);
                inventoryMapper.insert(insert);
            } else {
                beforeQty = inventory.getQty();
                Inventory update = new Inventory();
                update.setInventoryId(inventory.getInventoryId());
                update.setQty(beforeQty + item.getQty());
                inventoryMapper.updateById(update);
            }

            //写库存流水
            InventoryLog log = new InventoryLog();
            log.setBizType(1);
            log.setBizNo(exist.getStockInNo());
            log.setWarehouseId(exist.getWarehouseId());
            log.setLocationId(item.getLocationId());
            log.setGoodsId(item.getGoodsId());
            log.setBatchNo(batchNo);
            log.setBeforeQty(beforeQty);
            log.setChangeQty(item.getQty());
            log.setAfterQty(beforeQty + item.getQty());
            inventoryLogMapper.insert(log);

        }

        return updateStatus(stockInId, 3);
    }

    /**
     * 校验入库单主表与全部明细, 返回明细的数量汇总
     */
    private int checkStockIn(StockIn stockIn) {
        //入库类型必填
        if (stockIn.getInType() == null) {
            throw new RuntimeException("入库类型不能为空");
        }

        //仓库必须存在
        if (stockIn.getWarehouseId() == null) {
            throw new RuntimeException("仓库不能为空");
        }

        Warehouse warehouse = warehouseMapper.selectById(stockIn.getWarehouseId());
        if (warehouse == null) {
            throw new RuntimeException("仓库不存在, 请重新选择");
        }

        //根据类型判断往来对象(供应商/客户)
        if (stockIn.getInType() == 1) {
            if (stockIn.getBizId() == null) {
                throw new RuntimeException("采购入库必须选择供应商");
            }
        } else if (stockIn.getInType() == 2) {
            if (stockIn.getBizId() == null) {
                throw new RuntimeException("销售退货入库必须选择客户");
            }
        } else {
            stockIn.setBizId(null);
        }

        List<StockInItem> items = stockIn.getItemList();
        if (items == null || items.isEmpty()) {
            throw new RuntimeException("入库明细不能为空");
        }
        int totalQty = 0;
        for (StockInItem item : items) {
            totalQty += checkStockInItem(item, stockIn.getWarehouseId());
        }
        return totalQty;

    }

    /**
     * 校验单条明细, 返回该行的数量
     */
    private int checkStockInItem(StockInItem item, long warehouseId) {
        //商品必须选择并且存在
        if (item.getGoodsId() == null) {
            throw new RuntimeException("存在未选择商品的明细行");
        }
        Goods goods = goodsMapper.selectById(item.getGoodsId());
        //商品数量必须大于0
        if (item.getQty() <= 0) {
            throw new RuntimeException("商品" + goods.getGoodsName() + "的入库数量必须大于0");
        }
        //单价选填, 填了的话不能为负数
        if (item.getPrice() != null && item.getPrice().compareTo(BigDecimal.ZERO) < 0) {
            throw new RuntimeException("商品" + goods.getGoodsName() + "的单价不能为负数");
        }
        //库位必选, 并且必须挂靠在主仓库下
        if (item.getLocationId() == null) {
            throw new RuntimeException("商品" + goods.getGoodsName() + "未指定上架库位");
        }
        //生产日期不能晚于失效日期(只有两个值都填了的时候才比较)
        if (item.getProductionDate() != null && item.getExpireDate() != null &&
                item.getProductionDate().after(item.getExpireDate())) {
            throw new RuntimeException("生产日期不能晚于失效日期");
        }
        //批次号去空格, 并且如果没有填的话, 就插入一个空字符串
        item.setBatchNo(item.getBatchNo() == null ? "" : item.getBatchNo().trim());

        return item.getQty();
    }

    /**
     * 根据主键把单据的状态更新为指定值
     */
    private int updateStatus(Long stockInId, Integer status) {
        StockIn update = new StockIn();
        update.setStockInId(stockInId);
        update.setStatus(status);
        return stockInMapper.updateById(update);
    }

}