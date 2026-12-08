package com.fast.wms.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fast.wms.domain.Inventory;
import com.fast.wms.domain.InventoryLog;

import java.util.List;

/**
 * 实时库存 服务接口(供商品管理列表「库存」弹窗查询)
 */
public interface IInventoryService {

    /**
     * 查询某商品在各仓库/库位/批次的库存分布明细
     * @param goodsId 商品ID
     * @return 库存分布列表
     */
    List<Inventory> selectInventoryListByGoodsId(Long goodsId);

    /**
     * 分页查询某商品的库存流水
     * @param page 分页对象
     * @param goodsId 商品ID
     * @return 分页结果
     */
    Page<InventoryLog> selectLogListByGoodsId(Page<InventoryLog> page, Long goodsId);
}