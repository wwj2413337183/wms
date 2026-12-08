package com.fast.wms.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fast.wms.domain.Area;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 库区mapper
 */
@Mapper
public interface AreaMapper extends BaseMapper<Area> {

    /**
     * 分页查询库区列表
     * @param page 分页对象
     * @param area 查询参数
     * @return 分页结果
     */
    Page<Area> selectAreaList(@Param("page") Page<Area> page, @Param("area") Area area);


    /**
     * 不分页查询列表
     * @param area 查询条件
     * @return 列表数据
     */
    List<Area> selectAreaList(@Param("area") Area area);
}