package com.fast.wms.service.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fast.wms.domain.Supplier;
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

    /**
     * 分页查询供应商列表
     * @param page 分页对象
     * @param supplier 查询参数
     * @return 分页结果
     */
    @Override
    public Page<Supplier> selectSupplierList(Page<Supplier> page, Supplier supplier) {
        return supplierMapper.selectSupplierList(page, supplier);
    }

    /**
     * 根据供应商ID查询供应商信息
     * @param supplierId 供应商ID
     * @return 供应商信息
     */
    @Override
    public Supplier selectSupplierBySupplierId(Long supplierId) {
        return supplierMapper.selectById(supplierId);
    }

}