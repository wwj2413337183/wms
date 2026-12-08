package com.fast.wms.controller;

import com.fast.system.controller.BaseController;
import com.fast.system.domain.AjaxResult;
import com.fast.wms.domain.GoodsCategory;
import com.fast.wms.service.IGoodsCategoryService;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.*;

/**
 * 商品分类信息
 */
@RestController
@RequestMapping("/wms/category")
public class GoodsCategoryController extends BaseController {
    @Resource
    private IGoodsCategoryService goodsCategoryService;

    /**
     * 查询商品分类列表
     * 分类数据量小, 不分页, 一次性返回平铺列表由前端组装成树形结构(对齐菜单管理的处理方式)
     */
    @GetMapping("/selectCategoryList")
    public AjaxResult selectCategoryList(GoodsCategory category) {
        return success(goodsCategoryService.selectCategoryList(category));
    }

    /**
     * 根据分类ID查询商品分类信息
     */
    @GetMapping("/selectCategoryByCategoryId/{categoryId}")
    public AjaxResult selectCategoryByCategoryId(@PathVariable Long categoryId) {
        return success(goodsCategoryService.selectCategoryByCategoryId(categoryId));
    }

    /**
     * 新增商品分类
     */
    @PostMapping("/insertCategory")
    public AjaxResult insertCategory(@RequestBody GoodsCategory category) {
        return toAjax(goodsCategoryService.insertCategory(category));
    }

    /**
     * 修改商品分类
     */
    @PutMapping("/updateCategory")
    public AjaxResult updateCategory(@RequestBody GoodsCategory category) {
        return toAjax(goodsCategoryService.updateCategory(category));
    }

    /**
     * 删除商品分类
     */
    @DeleteMapping("/deleteCategoryByCategoryId/{categoryId}")
    public AjaxResult deleteCategoryByCategoryId(@PathVariable Long categoryId) {
        return toAjax(goodsCategoryService.deleteCategoryByCategoryId(categoryId));
    }
}