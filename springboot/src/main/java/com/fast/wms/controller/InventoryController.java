package com.fast.wms.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fast.system.controller.BaseController;
import com.fast.system.domain.AjaxResult;
import com.fast.system.domain.TableDataInfo;
import com.fast.wms.domain.Inventory;
import com.fast.wms.domain.InventoryLog;
import com.fast.wms.service.IInventoryService;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.*;

/**
 * 实时库存查询
 * <p>
 * 库存的展示挂在商品管理列表(库存列 + 「库存」弹窗), 这里只提供两个查询接口:
 * 库存分布明细 + 该商品的库存流水分页
 */
@RestController
@RequestMapping("/wms/inventory")
public class InventoryController extends BaseController {
    @Resource
    private IInventoryService inventoryService;

    /**
     * 查询某商品在各仓库/库位/批次的库存分布明细
     */
    @GetMapping("/selectInventoryByGoodsId/{goodsId}")
    public AjaxResult selectInventoryByGoodsId(@PathVariable Long goodsId) {
        return success(inventoryService.selectInventoryListByGoodsId(goodsId));
    }

    /**
     * 分页查询某商品的库存流水(最新在前)
     */
    @GetMapping("/selectLogByGoodsId")
    public TableDataInfo selectLogByGoodsId(Long goodsId) {
        Page<InventoryLog> page = startPage();
        page = inventoryService.selectLogListByGoodsId(page, goodsId);
        return getDataTable(page);
    }

    /**
     * 多条件分页查询库存列表
     */
    @GetMapping("/selectInventoryList")
    public TableDataInfo selectInventoryList(Inventory inventory) {
        Page<Inventory> page = startPage();
        page = inventoryService.selectInventoryList(page, inventory);
        return getDataTable(page);
    }

    /**
     * 多条件分页查询库存流水
     */
    @GetMapping("/selectLogList")
    public TableDataInfo selectLogList(InventoryLog inventoryLog) {
        Page<InventoryLog> page = startPage();
        page = inventoryService.selectLogList(page, inventoryLog);
        return getDataTable(page);
    }

}