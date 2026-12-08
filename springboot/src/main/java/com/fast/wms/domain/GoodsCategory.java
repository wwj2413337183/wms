package com.fast.wms.domain;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * 商品分类对象 goods_category
 *
 * 树形结构说明:
 * 表通过 parent_id 字段自关联(指向本表 category_id), parent_id=0 表示顶级分类
 * 后端返回平铺列表, 由前端按 parentId 递归组装成树形结构展示
 */
@Data
@TableName("goods_category")
public class GoodsCategory {
    //分类ID(主键)
    @TableId(value = "category_id", type = IdType.AUTO)
    private Long categoryId;
    //父分类ID(0=顶级分类)
    @TableField("parent_id")
    private Long parentId;
    //分类名称
    @TableField("category_name")
    private String categoryName;
    //显示排序(数字越小越靠前)
    @TableField("sort")
    private Integer sort;
    //创建时间(插入时由数据库 DEFAULT CURRENT_TIMESTAMP 自动填充, 后端不用手动赋值)
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @TableField("create_time")
    private Date createTime;
    //备注
    @TableField("remark")
    private String remark;
    //子分类列表(非数据库字段, 供树形结构组装使用, 查询时初始化为空列表避免前端判空)
    @TableField(exist = false)
    private List<GoodsCategory> children = new ArrayList<GoodsCategory>();
}