package com.fast.wms.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fast.system.domain.AjaxResult;
import com.fast.system.utils.SecurityUtils;
import com.fast.wms.domain.Supplier;
import com.fast.wms.mapper.SupplierMapper;
import com.fast.wms.service.ISupplierService;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;

import java.util.*;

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

    /**
     * 导入供应商Excel
     * @param list 从excel文件中读取到的供应商列表
     * @return 是否导入成功, 如果失败就返回失败明细
     */
    @Override
    public AjaxResult importSupplier(List<Supplier> list) {
        //如果在表中没有数据, 就直接告诉用户模板是空的
        if (list == null || list.isEmpty()) {
            throw new RuntimeException("导入失败, excel中没有数据");
        }
        //存放每一行的失败原因(比如: 第3行: 供应商编码不能为空), 最后一期返回给前端显示
        ArrayList<String> errors = new ArrayList<>();

        //存放已经通过校验的编码, 用来检查文件内部的编码重复
        Set<String> codes = new HashSet<>();

        //成功插入的条数
        int success = 0;

        for (int i = 0; i < list.size(); i++) {
            Supplier supplier = list.get(i);
            //excel 行号 = i + 2(第一行是表头, 数据是从第二行开始的, i从0数所以加2)
            int row = i + 2;

            //校验1: 供应商编码必须填
            if (supplier.getSupplierCode() == null || supplier.getSupplierCode().trim().isEmpty()) {
                errors.add("第" + row + "行: 供应商编码不能为空");
                continue; //这一行跳过, 继续看下一行
            }
            //校验2: 供应商名称必须填
            if (supplier.getSupplierName() == null || supplier.getSupplierName().trim().isEmpty()) {
                errors.add("第" + row + "行: 供应商名称不能为空");
                continue; //这一行跳过, 继续看下一行
            }
            //校验3: 文件内部的编码不能重复
            if (!codes.add(supplier.getSupplierCode().trim())) {
                errors.add("第" + row + "行: 供应商编码" + supplier.getSupplierCode() + "在文件中重复了");
                continue;
            }
            //校验4: 编码不能和数据库中已经有的编码重复
            Supplier exist = supplierMapper.selectOne(new QueryWrapper<Supplier>()
                    .eq("supplier_code", supplier.getSupplierCode().trim()));
            if (exist != null) {
                errors.add("第" + row + "行: 供应商编码" + supplier.getSupplierCode() + "已存在于系统中");
                continue;
            }

            //校验全部通过: 清理一下编码前后的空格, 并且记录创建人(当前登录的用户), 插入进数据库中
            supplier.setSupplierCode(supplier.getSupplierCode().trim());
            supplier.setCreateBy(SecurityUtils.getLoginUser().getUsername());
            supplierMapper.insert(supplier);
            success++;
        }

        //封装一下返回结果: msg是统计信息, errors是失败明细(前端展示)
        AjaxResult ajax = AjaxResult.success("导入完成: 成功" + success + "条, 失败" + errors.size() + "条");
        ajax.put("errors", errors);
        return ajax;
    }

}