package com.fast.wms.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fast.system.domain.AjaxResult;
import com.fast.system.utils.SecurityUtils;
import com.fast.wms.domain.Customer;
import com.fast.wms.domain.Goods;
import com.fast.wms.domain.GoodsCategory;
import com.fast.wms.mapper.CustomerMapper;
import com.fast.wms.mapper.GoodsCategoryMapper;
import com.fast.wms.mapper.GoodsMapper;
import com.fast.wms.service.ICustomerService;
import com.fast.wms.service.IGoodsCategoryService;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;

import java.util.*;

/**
 * 商品分类 业务实现类
 */
@Service
public class GoodsCategoryServiceImpl implements IGoodsCategoryService {
    @Resource
    private GoodsCategoryMapper goodsCategoryMapper;

    @Resource
    private GoodsMapper goodsMapper;

    /**
     * 查询商品分类列表
     *
     * @param category 查询参数
     * @return 分页结果
     */
    @Override
    public List<GoodsCategory> selectCategoryList(GoodsCategory category) {
        return goodsCategoryMapper.selectCategoryList(category);
    }


    /**
     * 根据商品分类ID查询商品分类信息
     *
     * @param categoryId 商品分类ID
     * @return 商品分类信息
     */
    @Override
    public GoodsCategory selectCategoryByCategoryId(Long categoryId) {
        return goodsCategoryMapper.selectById(categoryId);
    }

    /**
     * 新增商品分类
     *
     * @param category 表单参数
     * @return 是否新增成功
     */
    @Override
    public int insertCategory(GoodsCategory category) {
        //如果前端没有传父分类ID, 那就兜底设置为0, 避免插入null导致树形组装错乱
        if (category.getParentId() == null) {
            category.setParentId(0L);
        }

        //校验在同一个父级下分类名称是否重复
        GoodsCategory exist = goodsCategoryMapper.selectOne(new QueryWrapper<GoodsCategory>()
                .eq("parent_id", category.getParentId())
                .eq("category_name", category.getCategoryName()));
        //如果同一个父级下分类名称重复的话, 不允许新增
        if (exist != null) {
            throw new RuntimeException("分类名称" + category.getCategoryName() + "已存在");
        }

        return goodsCategoryMapper.insert(category);
    }

    /**
     * 修改商品分类
     *
     * @param category 表单参数
     * @return 是否修改成功
     */
    @Override
    public int updateCategory(GoodsCategory category) {
        //如果前端没有传父分类ID, 那就兜底设置为0, 避免插入null导致树形组装错乱
        if (category.getParentId() == null) {
            category.setParentId(0L);
        }

        //校验上级分类不能选择自己
        if (category.getCategoryId().equals(category.getParentId())) {
            throw new RuntimeException("上级分类不能选择自己");
        }

        //校验上级分类不能是自己的子孙分类
        Set<Long> childrenIds = new HashSet<>();
        collectChildrenIds(category.getCategoryId(), childrenIds);
        if (childrenIds.contains(category.getParentId())) {
            throw new RuntimeException("上级分类不能选择自己的子分类");
        }

        //校验在同一个父级下分类名称是否重复(排除自己)
        GoodsCategory exist = goodsCategoryMapper.selectOne(new QueryWrapper<GoodsCategory>()
                .eq("parent_id", category.getParentId())
                .eq("category_name", category.getCategoryName())
                .ne("category_id", category.getCategoryId()));
        //如果同一个父级下分类名称重复的话, 不允许新增
        if (exist != null) {
            throw new RuntimeException("分类名称" + category.getCategoryName() + "在同级下已存在");
        }

        //执行更新
        return goodsCategoryMapper.updateById(category);
    }

    /**
     * 递归收集某个分类的全部子孙分类ID
     */
    private void collectChildrenIds(Long parentId, Set<Long> ids) {
        List<GoodsCategory> children = goodsCategoryMapper.selectList(new QueryWrapper<GoodsCategory>()
                .eq("parent_id", parentId));
        for (GoodsCategory child : children) {
            ids.add(child.getCategoryId());
            collectChildrenIds(child.getCategoryId(), ids);
        }
    }

    /**
     * 删除商品分类(如果存在子分类时禁止删除)
     *
     * @param categoryId 商品分类ID
     * @return 是否删除成功
     */
    @Override
    public int deleteCategoryByCategoryId(Long categoryId) {
        //校验分类下是否还有子分类
        Long childCount = goodsCategoryMapper.selectCount(new QueryWrapper<GoodsCategory>()
                .eq("parent_id", categoryId));
        if (childCount != null && childCount > 0) {
            throw new RuntimeException("该分类下存在子分类, 不允许删除");
        }

        //校验分类下是否有商品, 如果有, 不允许删除该分类
        Long goodsCount = goodsMapper.selectCount(new QueryWrapper<Goods>()
                .eq("category_id", categoryId));
        if (goodsCount != null && goodsCount > 0) {
            throw new RuntimeException("该分类下存在商品, 不允许删除");
        }

        //执行删除
        return goodsCategoryMapper.deleteById(categoryId);
    }
}