package com.fast.wms.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fast.wms.domain.Supplier;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 供应商 Mapper
 */
@Mapper
public interface SupplierMapper extends BaseMapper<Supplier> {

    /**
     * 分页查询供应商列表
     * @param page 分页对象
     * @param supplier 查询参数
     * @return 分页结果
     */
    Page<Supplier> selectSupplierList(@Param("page") Page<Supplier> page, @Param("supplier") Supplier supplier);

}