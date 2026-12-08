package com.fast.wms.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fast.system.controller.BaseController;
import com.fast.system.domain.AjaxResult;
import com.fast.system.domain.TableDataInfo;
import com.fast.wms.domain.Warehouse;
import com.fast.wms.service.IWarehouseService;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.*;

/**
 * 仓库信息
 */
@RestController
@RequestMapping("/wms/warehouse")
public class WarehouseController extends BaseController {
    @Resource
    private IWarehouseService warehouseService;

    /**
     * 分页查询仓库列表
     */
    @GetMapping("/selectWarehouseList")
    public TableDataInfo selectWarehouseList(Warehouse warehouse) {
        Page<Warehouse> page = startPage();
        page = warehouseService.selectWarehouseList(page, warehouse);
        return getDataTable(page);
    }

    /**
     * 查询全部仓库(不分页, 库区表单的"所属仓库"下拉数据源)
     */
    @GetMapping("/selectWarehouseAll")
    public AjaxResult selectWarehouseAll() {
        return success(warehouseService.selectWarehouseAll());
    }

    /**
     * 查询仓库结构树(仓库→库区→库位三级, 左侧树面板数据源)
     */
    @GetMapping("/selectWarehouseTree")
    public AjaxResult selectWarehouseTree() {
        return success(warehouseService.selectWarehouseTree());
    }

    /**
     * 根据仓库ID查询仓库信息
     */
    @GetMapping("/selectWarehouseByWarehouseId/{warehouseId}")
    public AjaxResult selectWarehouseByWarehouseId(@PathVariable Long warehouseId) {
        return success(warehouseService.selectWarehouseByWarehouseId(warehouseId));
    }

    /**
     * 新增仓库
     */
    @PostMapping("/insertWarehouse")
    public AjaxResult insertWarehouse(@RequestBody Warehouse warehouse) {
        return toAjax(warehouseService.insertWarehouse(warehouse));
    }

    /**
     * 修改仓库
     */
    @PutMapping("/updateWarehouse")
    public AjaxResult updateWarehouse(@RequestBody Warehouse warehouse) {
        return toAjax(warehouseService.updateWarehouse(warehouse));
    }

    /**
     * 删除仓库(有库区挂靠时后端校验拦截)
     */
    @DeleteMapping("/deleteWarehouseByWarehouseIds/{warehouseIds}")
    public AjaxResult deleteWarehouseByWarehouseIds(@PathVariable Long[] warehouseIds) {
        return toAjax(warehouseService.deleteWarehouseByWarehouseIds(warehouseIds));
    }
}