package com.fast.wms.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fast.wms.domain.Goods;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 商品 Mapper
 */
@Mapper
public interface GoodsMapper extends BaseMapper<Goods> {

    /**
     * 分页查询商品列表
     * @param page 分页对象
     * @param goods 查询参数
     * @return 分页结果
     */
    Page<Goods> selectGoodsList(@Param("page") Page<Goods> page, @Param("goods") Goods goods);


    /**
     * 不分页查询列表
     * @param goods 查询条件
     * @return 列表数据
     */
    List<Goods> selectGoodsList(@Param("goods") Goods goods);
}