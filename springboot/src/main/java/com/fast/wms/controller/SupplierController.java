package com.fast.wms.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fast.system.controller.BaseController;
import com.fast.system.domain.AjaxResult;
import com.fast.system.domain.TableDataInfo;
import com.fast.wms.domain.Supplier;
import com.fast.wms.service.ISupplierService;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 供应商相关
 */
@RestController
@RequestMapping("/wms/supplier")
public class SupplierController extends BaseController {
    @Resource
    private ISupplierService supplierService;

    /**
     * 查询供应商列表
     */
    @GetMapping("/selectSupplierList")
    public TableDataInfo selectSupplierList(Supplier supplier) {
        Page<Supplier> page = startPage();
        page = supplierService.selectSupplierList(page, supplier);
        return getDataTable(page);
    }

    /**
     * 根据供应商ID查询供应商信息
     */
    @GetMapping("/selectSupplierBySupplierId/{supplierId}")
    public AjaxResult selectSupplierBySupplierId(@PathVariable Long supplierId) {
        return success(supplierService.selectSupplierBySupplierId(supplierId));
    }

}