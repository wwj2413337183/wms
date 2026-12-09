package com.fast.wms.mapper;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fast.wms.domain.StockWarning;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/***
 * 库存预警 mapper
 */
@Mapper
public interface StockWarningMapper {

    /**
     * 多条件分页查询库存预警列表
     *
     * @param page  分页对象
     * @param query 查询条件
     * @return 分页结果
     */
    Page<StockWarning> selectWarningList(@Param("page") Page<StockWarning> page, @Param("query") StockWarning query);
}