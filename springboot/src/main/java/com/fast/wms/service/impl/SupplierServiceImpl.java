package com.fast.wms.service.impl;

import com.fast.wms.mapper.SupplierMapper;
import com.fast.wms.service.ISupplierService;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;

/**
 * 供应商 业务实现类
 */
@Service
public class SupplierServiceImpl implements ISupplierService {
    @Resource
    private SupplierMapper supplierMapper;

}