package com.fast.wms.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fast.system.utils.SecurityUtils;
import com.fast.wms.domain.*;
import com.fast.wms.mapper.*;
import com.fast.wms.service.IStockCheckService;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.text.SimpleDateFormat;
import java.util.*;

/**
 * 盘点单 业务处理类
 */
@Service
public class StockCheckServiceImpl implements IStockCheckService {
    @Resource
    private StockCheckMapper stockCheckMapper;
    @Resource
    private StockCheckItemMapper stockCheckItemMapper;
    //校验盘点范围的仓库/库区/分类/商品时直查这些基础数据表
    @Resource
    private WarehouseMapper warehouseMapper;
    @Resource
    private AreaMapper areaMapper;
    @Resource
    private GoodsCategoryMapper goodsCategoryMapper;
    @Resource
    private GoodsMapper goodsMapper;
    //按库区盘点要把库区转成库位集合查库存
    @Resource
    private LocationMapper locationMapper;
    //生成快照与审核调账时读写库存、写流水
    @Resource
    private InventoryMapper inventoryMapper;
    @Resource
    private InventoryLogMapper inventoryLogMapper;

    /**
     * 分页查询盘点单列表
     * @param page 分页对象
     * @param stockCheck 查询参数(单号/状态/仓库/时间段)
     * @return 分页结果
     */
    @Override
    public Page<StockCheck> selectStockCheckList(Page<StockCheck> page, StockCheck stockCheck) {
        return stockCheckMapper.selectStockCheckList(page, stockCheck);
    }

    /**
     * 根据盘点单ID查询盘点单详情(主单联表带出名称 + 全部明细)
     * @param checkId 盘点单ID
     * @return 盘点单
     */
    @Override
    public StockCheck selectStockCheckByCheckId(Long checkId) {
        StockCheck stockCheck = stockCheckMapper.selectStockCheckByCheckId(checkId);
        if (stockCheck != null) {
            stockCheck.setItemList(stockCheckItemMapper.selectItemsByCheckId(checkId));
        }
        return stockCheck;
    }

    /**
     * 新增盘点单(按范围对当前库存 qty>0 做账面快照, 状态置为待盘点)
     * @param stockCheck 盘点单
     * @return 是否新增成功
     */
    @Override
    @Transactional
    public int insertStockCheck(StockCheck stockCheck) {
        //校验范围参数
        List<Long> goodsIdList = checkStockCheck(stockCheck);

        //进行同一个仓库中的互斥校验, 如果存在未完成的盘点单, 就防止两张单子的快照互相打架
        int unfinished = stockCheckMapper.selectUnfinishedCount(stockCheck.getWarehouseId());
        if (unfinished > 0) {
            throw new RuntimeException("该仓库存在未完成的盘点单, 请先完成或取消后再创建新盘点");
        }

        //根据范围查询当前的库存
        List<Inventory> inventoryList = selectSnapshotInventory(stockCheck, goodsIdList);
        if (inventoryList.isEmpty()) {
            throw new RuntimeException("所选范围内无在库的库存, 无需盘点");
        }

        // 生成单号并且插入制单人和初始状态0以及明细条数
        stockCheck.setCheckNo(generateCheckNo());
        stockCheck.setTotalItems(inventoryList.size());
        stockCheck.setStatus(0);
        stockCheck.setCreateBy(SecurityUtils.getLoginUser().getUsername());

        //插入数据
        int rows = stockCheckMapper.insert(stockCheck);
        for (Inventory inventory : inventoryList) {
            StockCheckItem item = new StockCheckItem();
            item.setCheckId(stockCheck.getCheckId());
            item.setGoodsId(inventory.getGoodsId());
            item.setLocationId(inventory.getLocationId());
            item.setBatchNo(inventory.getBatchNo());
            item.setBookQty(inventory.getQty());
            stockCheckItemMapper.insert(item);
        }

        return rows;
    }

    /**
     * 开始盘点(待盘点 0 → 盘点中 1)
     * @param checkId 盘点单ID
     * @return 是否开始成功
     */
    @Override
    public int startCheck(Long checkId) {
        StockCheck exist = stockCheckMapper.selectById(checkId);
        if (exist == null) {
            throw new RuntimeException("盘点单不存在");
        }
        if (exist.getStatus() != 0) {
            throw new RuntimeException("只有待盘点状态的盘点单才能开始盘点");
        }
        return updateStatus(checkId, 1);
    }

    /**
     * 保存实盘录入(盘点中可多次调用, 只更新明细 actual_qty)
     * @param stockCheck 盘点单(携带 checkId 与 itemList)
     * @return 保存的明细行数
     */
    @Override
    @Transactional
    public int saveCheckItems(StockCheck stockCheck) {
        StockCheck exist = stockCheckMapper.selectById(stockCheck.getCheckId());
        if (exist == null) {
            throw new RuntimeException("盘点单不存在");
        }
        if (exist.getStatus() != 1) {
            throw new RuntimeException("只有盘点中的盘点单才能保存实盘录入");
        }

        List<StockCheckItem> items = stockCheck.getItemList();
        if (items == null || items.isEmpty()) {
            throw new RuntimeException("盘点明细不能为空");
        }

        //先查询该盘点单的全部明细做归属校验, 防止串单改到别的盘点单
        List<StockCheckItem> existItems = stockCheckItemMapper.selectItemsByCheckId(stockCheck.getCheckId());
        HashSet<Long> existItemIds = new HashSet<>();
        for (StockCheckItem existItem : existItems) {
            existItemIds.add(existItem.getItemId());
        }
        for (StockCheckItem item : items) {
            if (item.getItemId() == null || !existItemIds.contains(item.getItemId())) {
                throw new RuntimeException("存在不属于该盘点单的明细行, 无法保存");
            }
            //实盘数量不能为负数
            if (item.getActualQty() < 0 && item.getActualQty() != null) {
                throw new RuntimeException("实盘数量不能为负数");
            }
            stockCheckItemMapper.update(null, new UpdateWrapper<StockCheckItem>()
                    .eq("item_id", item.getItemId())
                    .set("actual_qty", item.getActualQty()));
        }

        return items.size();
    }

    /**
     * 提交盘点(盘点中 1 → 待审核 2): 校验全部明细已录入, 逐条固化差异 diff = 实盘 - 账面
     * @param checkId 盘点单ID
     * @return 是否提交成功
     */
    @Override
    @Transactional
    public int submitCheck(Long checkId) {
        StockCheck exist = stockCheckMapper.selectById(checkId);
        if (exist == null) {
            throw new RuntimeException("盘点单不存在");
        }
        if (exist.getStatus() != 1) {
            throw new RuntimeException("只有盘点中的盘点单才能提交");
        }

        List<StockCheckItem> items = stockCheckItemMapper.selectItemsByCheckId(checkId);
        int unentered = 0;
        for (StockCheckItem item : items) {
            if (item.getActualQty() == null) {
                unentered++;
            }
        }
        if (unentered > 0) {
            throw new RuntimeException("还有 " + unentered + " 条明细未录入实盘数量, 不能提交");
        }

        for (StockCheckItem item : items) {
            StockCheckItem update = new StockCheckItem();
            update.setItemId(item.getItemId());
            update.setDiffQty(item.getActualQty() - item.getBookQty());
            stockCheckItemMapper.updateById(update);
        }
        return updateStatus(checkId, 2);
    }

    /**
     * 审核通过(待审核 2 → 已完成 3): 差异自动调账(盘盈加/盘亏减)、同事务写库存流水(业务类型=盘点)
     * @param checkId 盘点单ID
     * @return 是否审核成功
     */
    @Override
    @Transactional
    public int auditCheck(Long checkId) {
        StockCheck exist = stockCheckMapper.selectById(checkId);
        if (exist == null) {
            throw new RuntimeException("盘点单不存在");
        }
        if (exist.getStatus() != 2) {
            throw new RuntimeException("只有待审核状态的盘点单才能审核");
        }
        //用联表查询: 报错消息需要带出商品名称/库位编码, 基础 selectById 只有数据库字段
        List<StockCheckItem> items = stockCheckItemMapper.selectItemsByCheckId(checkId);

        for (StockCheckItem item : items) {
            int diff = item.getDiffQty() == null ? 0 : item.getDiffQty();
            if (diff == 0) {
                continue;
            }
            String batchDesc = item.getBatchNo() == null || item.getBatchNo().isEmpty()
                    ? "空批次" : "批次'" + item.getBatchNo() + "'";

            //按"仓库+库位+商品+批次"四维度查当前库存(注意: 是当前值而非快照值)
            Inventory inventory = inventoryMapper.selectOne(new QueryWrapper<Inventory>()
                    .eq("warehouse_id", exist.getWarehouseId())
                    .eq("location_id", item.getLocationId())
                    .eq("goods_id", item.getGoodsId())
                    .eq("batch_no", item.getBatchNo()));

            int beforeQty;
            if (diff > 0) {
                //盘盈: 查不到就新建该维度库存记录, 数量直接从盘盈量起算
                if (inventory == null) {
                    beforeQty = 0;
                    Inventory insert = new Inventory();
                    insert.setWarehouseId(exist.getWarehouseId());
                    insert.setLocationId(item.getLocationId());
                    insert.setGoodsId(item.getGoodsId());
                    insert.setBatchNo(item.getBatchNo());
                    insert.setQty(diff);
                    insert.setFrozenQty(0);
                    inventoryMapper.insert(insert);
                } else {
                    beforeQty = inventory.getQty();
                    Inventory update = new Inventory();
                    update.setInventoryId(inventory.getInventoryId());
                    update.setQty(beforeQty + diff);
                    inventoryMapper.updateById(update);
                }
            } else {
                //盘亏: 维度不存在或当前可用库存不足直接整单拦截, 被冻结的部分不允许盘亏调减
                if (inventory == null) {
                    throw new RuntimeException("商品'" + item.getGoodsName() + "'在库位'" + item.getLocationCode()
                            + "'的" + batchDesc + "库存已不存在, 无法盘亏调减, 请取消本单重盘");
                }
                beforeQty = inventory.getQty();
                int availableQty = beforeQty - inventory.getFrozenQty();
                if (availableQty < -diff) {
                    throw new RuntimeException("商品'" + item.getGoodsName() + "'在库位'" + item.getLocationCode()
                            + "'的" + batchDesc + "当前可用库存不足(在库" + beforeQty + ", 冻结" + inventory.getFrozenQty()
                            + ", 可用" + availableQty + "), 本次盘亏调减" + (-diff) + ", 请取消本单重盘");
                }
                Inventory update = new Inventory();
                update.setInventoryId(inventory.getInventoryId());
                update.setQty(beforeQty + diff);
                inventoryMapper.updateById(update);
            }

            //写库存流水(变动前 + 带符号变动量 + 变动后, 全程留痕)
            InventoryLog log = new InventoryLog();
            log.setBizType(5);
            log.setBizNo(exist.getCheckNo());
            log.setWarehouseId(exist.getWarehouseId());
            log.setLocationId(item.getLocationId());
            log.setGoodsId(item.getGoodsId());
            log.setBatchNo(item.getBatchNo());
            log.setBeforeQty(beforeQty);
            log.setChangeQty(diff);
            log.setAfterQty(beforeQty + diff);
            inventoryLogMapper.insert(log);
        }

        //全部差异调账成功, 单据置为终态"已完成"
        return updateStatus(checkId, 3);
    }

    /**
     * 驳回(待审核 2 → 盘点中 1), 退回修正实盘数量后重新提交
     * @param checkId 盘点单ID
     * @return 是否驳回成功
     */
    @Override
    public int rejectCheck(Long checkId) {
        StockCheck exist = stockCheckMapper.selectById(checkId);
        if (exist == null) {
            throw new RuntimeException("盘点单不存在");
        }
        if (exist.getStatus() != 2) {
            throw new RuntimeException("只有待审核状态的盘点单才能驳回");
        }
        return updateStatus(checkId, 1);
    }

    /**
     * 取消(待盘点 0 / 盘点中 1 / 待审核 2 → 已取消 4)
     * @param checkId 盘点单ID
     * @return 是否取消成功
     */
    @Override
    public int cancelCheck(Long checkId) {
        StockCheck exist = stockCheckMapper.selectById(checkId);
        if (exist == null) {
            throw new RuntimeException("盘点单不存在");
        }
        if (exist.getStatus() != 0 && exist.getStatus() != 1 && exist.getStatus() != 2) {
            throw new RuntimeException("只有待盘点、盘点中或待审核状态的盘点单才能取消");
        }
        return updateStatus(checkId, 4);
    }

    @Override
    @Transactional
    public int deleteStockCheckByCheckIds(Long[] checkIds) {
        int rows = 0;
        for (Long checkId : checkIds) {
            StockCheck exist = stockCheckMapper.selectById(checkId);
            if (exist == null) {
                continue;
            }
            if (exist.getStatus() != 0) {
                throw new RuntimeException("盘点单" + exist.getCheckNo() + "不是待盘点状态, 不能删除");
            }
            stockCheckItemMapper.deleteByCheckId(checkId);
            rows += stockCheckMapper.deleteById(checkId);
        }
        return rows;
    }

    /**
     * 校验盘点单范围参数(新增共用), 返回规范化后的商品ID集合(scope=4时非空, 其余范围返回空集合)
     * 范围字段与范围不匹配的字段强制置空, 防误传
     */
    private List<Long> checkStockCheck(StockCheck stockCheck) {
        //校验1: 范围合法(1-4)
        if (stockCheck.getScope() == null || stockCheck.getScope() < 1 || stockCheck.getScope() > 4) {
            throw new RuntimeException("盘点范围不合法");
        }

        //校验2: 仓库必须存在
        if (stockCheck.getWarehouseId() == null) {
            throw new RuntimeException("仓库不能为空");
        }
        Warehouse warehouse = warehouseMapper.selectById(stockCheck.getWarehouseId());
        if (warehouse == null) {
            throw new RuntimeException("仓库不存在, 请重新选择");
        }

        List<Long> goodsIdList = new ArrayList<>();
        if (stockCheck.getScope() == 2) {
            //校验3(按库区): 库区必选、存在且挂靠所选仓库
            if (stockCheck.getAreaId() == null) {
                throw new RuntimeException("按库区盘点必须选择库区");
            }
            Area area = areaMapper.selectById(stockCheck.getAreaId());
            if (area == null) {
                throw new RuntimeException("库区不存在, 请重新选择");
            }
            if (!area.getWarehouseId().equals(stockCheck.getWarehouseId())) {
                throw new RuntimeException("库区'" + area.getAreaName() + "'不属于所选仓库");
            }
            stockCheck.setCategoryId(null);
            stockCheck.setGoodsIds(null);
        } else if (stockCheck.getScope() == 3) {
            //校验4(按分类): 分类必选且存在
            if (stockCheck.getCategoryId() == null) {
                throw new RuntimeException("按商品分类盘点必须选择分类");
            }
            if (goodsCategoryMapper.selectById(stockCheck.getCategoryId()) == null) {
                throw new RuntimeException("商品分类不存在, 请重新选择");
            }
            stockCheck.setAreaId(null);
            stockCheck.setGoodsIds(null);
        } else if (stockCheck.getScope() == 4) {
            //校验5(按指定商品): ID集合非空、格式合法、逐个存在
            if (stockCheck.getGoodsIds() == null || stockCheck.getGoodsIds().trim().isEmpty()) {
                throw new RuntimeException("按指定商品盘点必须选择商品");
            }
            Set<Long> goodsIdSet = new LinkedHashSet<>();
            for (String s : stockCheck.getGoodsIds().split(",")) {
                String trimmed = s.trim();
                if (trimmed.isEmpty()) {
                    continue;
                }
                Long goodsId;
                try {
                    goodsId = Long.parseLong(trimmed);
                } catch (NumberFormatException e) {
                    throw new RuntimeException("指定商品ID格式不合法: " + trimmed);
                }
                goodsIdSet.add(goodsId);
            }
            if (goodsIdSet.isEmpty()) {
                throw new RuntimeException("按指定商品盘点必须选择商品");
            }
            for (Long goodsId : goodsIdSet) {
                if (goodsMapper.selectById(goodsId) == null) {
                    throw new RuntimeException("商品(ID:" + goodsId + ")不存在, 请重新选择");
                }
            }
            goodsIdList.addAll(goodsIdSet);
            //规范化后的ID集合(去空格/去重)回存主单
            StringBuilder builder = new StringBuilder();
            for (Long goodsId : goodsIdList) {
                if (builder.length() > 0) {
                    builder.append(',');
                }
                builder.append(goodsId);
            }
            stockCheck.setGoodsIds(builder.toString());
            stockCheck.setAreaId(null);
            stockCheck.setCategoryId(null);
        } else {
            //全仓: 范围字段全部置空
            stockCheck.setAreaId(null);
            stockCheck.setCategoryId(null);
            stockCheck.setGoodsIds(null);
        }
        return goodsIdList;
    }

    /**
     * 按盘点范围查询当前库存(qty>0)作为账面快照数据源
     */
    private List<Inventory> selectSnapshotInventory(StockCheck stockCheck, List<Long> goodsIdList) {
        QueryWrapper<Inventory> wrapper = new QueryWrapper<>();
        wrapper.eq("warehouse_id", stockCheck.getWarehouseId());
        wrapper.gt("qty", 0);
        if (stockCheck.getScope() == 2) {
            //库区范围: 先取该库区下全部库位, 再按库位集合过滤
            List<Location> locations = locationMapper.selectList(new QueryWrapper<Location>()
                    .eq("area_id", stockCheck.getAreaId()));
            List<Long> locationIds = new ArrayList<>();
            for (Location location : locations) {
                locationIds.add(location.getLocationId());
            }
            if (locationIds.isEmpty()) {
                return new ArrayList<>();
            }
            wrapper.in("location_id", locationIds);
        } else if (stockCheck.getScope() == 3) {
            //分类范围: 收集所选分类及其全部子分类下的商品, 再按商品集合过滤
            List<Long> categoryIds = new ArrayList<>();
            collectCategoryIds(stockCheck.getCategoryId(), categoryIds);
            List<Goods> goodsList = goodsMapper.selectList(new QueryWrapper<Goods>()
                    .in("category_id", categoryIds));
            List<Long> categoryGoodsIds = new ArrayList<>();
            for (Goods goods : goodsList) {
                categoryGoodsIds.add(goods.getGoodsId());
            }
            if (categoryGoodsIds.isEmpty()) {
                return new ArrayList<>();
            }
            wrapper.in("goods_id", categoryGoodsIds);
        } else if (stockCheck.getScope() == 4) {
            wrapper.in("goods_id", goodsIdList);
        }
        //按库位→商品排序, 现场可按库位顺序逐条盘点
        wrapper.orderByAsc("location_id", "goods_id");
        return inventoryMapper.selectList(wrapper);
    }

    /**
     * 递归收集分类自身及其全部子分类ID(按分类盘点时含子分类)
     */
    private void collectCategoryIds(Long parentId, List<Long> categoryIds) {
        categoryIds.add(parentId);
        List<GoodsCategory> children = goodsCategoryMapper.selectList(new QueryWrapper<GoodsCategory>()
                .eq("parent_id", parentId));
        for (GoodsCategory child : children) {
            collectCategoryIds(child.getCategoryId(), categoryIds);
        }
    }

    /**
     * 生成盘点单号: PD + yyyyMMdd + 4位流水
     * 取当天前缀下的最大单号解析尾号+1; 并发撞号由数据库唯一索引 uk_check_no 兜底拦截
     */
    private String generateCheckNo() {
        String prefix = "PD" + new SimpleDateFormat("yyyyMMdd").format(new Date());
        String maxNo = stockCheckMapper.selectStockCheckMaxNo(prefix);
        int seq = 1;
        if (maxNo != null && maxNo.length() > prefix.length()) {
            seq = Integer.parseInt(maxNo.substring(prefix.length())) + 1;
        }
        return prefix + String.format("%04d", seq);
    }

    /**
     * 按主键把单据状态更新为指定值(只更新 status 一个字段)
     */
    private int updateStatus(Long checkId, Integer status) {
        StockCheck update = new StockCheck();
        update.setCheckId(checkId);
        update.setStatus(status);
        return stockCheckMapper.updateById(update);
    }
}//、