package com.fast.wms.service.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fast.wms.domain.Inventory;
import com.fast.wms.domain.InventoryLog;
import com.fast.wms.mapper.InventoryLogMapper;
import com.fast.wms.mapper.InventoryMapper;
import com.fast.wms.service.IInventoryService;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 实时库存 业务处理类
 */
@Service
public class InventoryServiceImpl implements IInventoryService {
    @Resource
    private InventoryMapper inventoryMapper;

    @Resource
    private InventoryLogMapper inventoryLogMapper;

    /**
     * 查询某商品在各仓库/库位/批次的库存分布明细
     * @param goodsId 商品ID
     * @return 库存分布列表
     */
    @Override
    public List<Inventory> selectInventoryListByGoodsId(Long goodsId) {
        return inventoryMapper.selectInventoryListByGoodsId(goodsId);
    }

    /**
     * 分页查询某商品的库存流水
     * @param page 分页对象
     * @param goodsId 商品ID
     * @return 分页结果
     */
    @Override
    public Page<InventoryLog> selectLogListByGoodsId(Page<InventoryLog> page, Long goodsId) {
        return inventoryLogMapper.selectLogListByGoodsId(page, goodsId);
    }
}