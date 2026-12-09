package com.fast.wms.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fast.wms.domain.Inventory;
import com.fast.wms.domain.InventoryLog;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 实时库存 Mapper
 */
@Mapper
public interface InventoryMapper extends BaseMapper<Inventory> {

    /**
     * 按商品维度汇总库存(商品管理列表填充"当前库存/可用库存"列用)
     * @param goodsIds 商品ID集合
     * @return 每个商品一条汇总(goodsId + totalQty 在库合计 + availableQty 可用合计)
     */
    List<Inventory> selectInventorySumByGoodsIds(@Param("goodsIds") List<Long> goodsIds);

    /**
     * 查询某商品在各仓库/库位/批次的库存分布明细(联表带出仓库名称与库位编码)
     * @param goodsId 商品ID
     * @return 库存分布列表
     */
    List<Inventory> selectInventoryListByGoodsId(@Param("goodsId") Long goodsId);

    /**
     * 多条件分页查询库存列表
     * @param page 分页对象
     * @param inventory 查询条件
     * @return 分页结果
     */
    Page<Inventory> selectInventoryList(@Param("page") Page<Inventory> page, @Param("inventory")  Inventory inventory);
}