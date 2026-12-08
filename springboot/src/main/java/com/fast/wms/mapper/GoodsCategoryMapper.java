package com.fast.wms.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.fast.wms.domain.GoodsCategory;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 商品分类mapper
 */
@Mapper
public interface GoodsCategoryMapper extends BaseMapper<GoodsCategory> {

    /**
     * 查询商品分类列表(平铺全量数据, 不分页, 因为分类数据量小, 前端树展示)
     * @param category 查询参数
     * @return 分页结果
     */
    List<GoodsCategory> selectCategoryList(@Param("category") GoodsCategory category);
}