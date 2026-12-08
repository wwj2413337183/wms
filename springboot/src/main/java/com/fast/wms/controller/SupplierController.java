package com.fast.wms.controller;

import com.fast.system.controller.BaseController;
import com.fast.wms.service.ISupplierService;
import jakarta.annotation.Resource;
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

}