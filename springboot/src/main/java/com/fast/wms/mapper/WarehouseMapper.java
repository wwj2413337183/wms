package com.fast.wms.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fast.wms.domain.Warehouse;
import com.fast.wms.domain.Warehouse;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 仓库mapper
 */
@Mapper
public interface WarehouseMapper extends BaseMapper<Warehouse> {

    /**
     * 分页查询仓库列表
     * @param page 分页对象
     * @param warehouse 查询参数
     * @return 分页结果
     */
    Page<Warehouse> selectWarehouseList(@Param("page") Page<Warehouse> page, @Param("warehouse") Warehouse warehouse);


    /**
     * 不分页查询列表
     * @param warehouse 查询条件
     * @return 列表数据
     */
    List<Warehouse> selectWarehouseList(@Param("warehouse") Warehouse warehouse);
}