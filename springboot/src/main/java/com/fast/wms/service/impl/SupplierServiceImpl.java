package com.fast.wms.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fast.system.utils.SecurityUtils;
import com.fast.wms.domain.Supplier;
import com.fast.wms.mapper.SupplierMapper;
import com.fast.wms.service.ISupplierService;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.List;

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

    /**
     * 新增供应商
     * @param supplier 表单参数
     * @return 是否新增成功
     */
    @Override
    public int insertSupplier(Supplier supplier) {
        // 第一步: 校验供应商编码是否已存在
        // QueryWrapper 是mybatis plus提供的查询条件构造器, 用来拼接where条件的
        // .eq("supplier_code", supplier.getSupplierCode())); 相当于sql里的 where supplier_code = ?
        // selectOne 表示按照条件只查询一条数据, 如果查不到就返回null, 查到的话就返回一个Supplier对象
        Supplier exist = supplierMapper.selectOne(new QueryWrapper<Supplier>()
                .eq("supplier_code", supplier.getSupplierCode()));
        //如果查到了, 说明在数据库中已经有同样的编码了, 因此, 不允许新增
        if (exist != null) {
            throw new RuntimeException("供应商编码" + supplier.getSupplierCode() + "已存在");
        }

        // 第二步: 记录一下是谁创建的这条数据
        supplier.setCreateBy(SecurityUtils.getLoginUser().getUsername());

        // 第三步: 执行插入
        return supplierMapper.insert(supplier);
    }

    /**
     * 修改供应商
     * @param supplier 表单参数
     * @return 是否修改成功
     */
    @Override
    public int updateSupplier(Supplier supplier) {
        //校验供应商编码是否已存在, 并且把自己本身排除在外
        //对应的sql: where supplier_code = ? and supplier_id != ?
        Supplier exist = supplierMapper.selectOne(new QueryWrapper<Supplier>()
                .eq("supplier_code", supplier.getSupplierCode())
                .ne("supplier_id", supplier.getSupplierId())
        );
        //如果查到了, 说明在数据库中已经有同样的编码了, 因此, 不允许新增
        if (exist != null) {
            throw new RuntimeException("供应商编码" + supplier.getSupplierCode() + "已存在");
        }

        // 记录一下是谁修改了这条数据
        supplier.setUpdateBy(SecurityUtils.getLoginUser().getUsername());

        return supplierMapper.updateById(supplier);
    }

    /**
     * 删除供应商
     * @param supplierIds 供应商ID数组
     * @return 是否删除成功
     */
    @Override
    public int deleteSupplierBySupplierIds(Long[] supplierIds) {
        return supplierMapper.deleteBatchIds(Arrays.asList(supplierIds));
    }

    /**
     * 不分页查询列表
     * @param supplier 查询条件
     * @return 列表数据
     */
    @Override
    public List<Supplier> selectSupplierList(Supplier supplier) {
        return supplierMapper.selectSupplierList(supplier);
    }

}