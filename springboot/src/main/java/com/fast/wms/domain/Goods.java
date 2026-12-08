package com.fast.wms.domain;

import com.alibaba.excel.annotation.ExcelIgnore;
import com.alibaba.excel.annotation.ExcelProperty;
import com.alibaba.excel.annotation.format.DateTimeFormat;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.util.Date;
import java.util.List;

/**
 * 商品对象 goods
 *
 * 字段裁剪说明(按需求, 对齐 goods_category 的通用字段风格):
 * 1. 没有条形码字段 —— 不做条码扫描场景
 * 2. 没有状态字段 —— 不存在启用/停用流转
 * 3. 没有创建者/更新者/更新时间字段 —— 创建时间由数据库 DEFAULT CURRENT_TIMESTAMP 自动填充
 *
 * EasyExcel 导出说明:
 * 1. 加了 @ExcelProperty 的字段会导出到 Excel, 注解里的中文就是 Excel 的列头
 * 2. 加了 @ExcelIgnore 的字段不导出(主键、内部ID这类字段没必要给用户看)
 * 3. 字段的声明顺序 = Excel 的列顺序
 */
@Data
@TableName("goods")
public class Goods {
    //商品ID(主键, 仅系统内部使用, 不导出)
    @ExcelIgnore
    @TableId(value = "goods_id", type = IdType.AUTO)
    private Long goodsId;
    //商品编码(全系统唯一, 唯一索引 uk_goods_code 兜底)
    @ExcelProperty("商品编码")
    @TableField("goods_code")
    private String goodsCode;
    //商品名称
    @ExcelProperty("商品名称")
    @TableField("goods_name")
    private String goodsName;
    //商品分类ID(关联 goods_category.category_id, 仅系统内部使用, 不导出)
    @ExcelIgnore
    @TableField("category_id")
    private Long categoryId;
    /*
     * 商品分类名称(非数据库字段)
     * 用途1: 列表查询时 left join goods_category 带出分类名称, 前端直接显示
     * 用途2: Excel 导入时读的就是这一列, Service 层再按名称反查 categoryId
     */
    @ExcelProperty("商品分类")
    @TableField(exist = false)
    private String categoryName;
    //规格型号
    @ExcelProperty("规格型号")
    @TableField("spec")
    private String spec;
    //基本单位(个/条/盒/米...)
    @ExcelProperty("基本单位")
    @TableField("unit")
    private String unit;
    //安全库存下限(低库存预警依据)
    @ExcelProperty("安全库存下限")
    @TableField("min_stock")
    private Integer minStock;
    //库存上限(超储预警依据, NULL=不设上限)
    @ExcelProperty("库存上限")
    @TableField("max_stock")
    private Integer maxStock;
    //创建时间(插入时由数据库 DEFAULT CURRENT_TIMESTAMP 自动填充, 后端不用手动赋值)
    @ExcelProperty("创建时间")
    @DateTimeFormat("yyyy-MM-dd HH:mm:ss")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @TableField("create_time")
    private Date createTime;
    //备注
    @ExcelProperty("备注")
    @TableField("remark")
    private String remark;
    /*
     * 分类ID集合(非数据库字段, 查询条件专用, 不导出)
     * 用户在下拉里选了某个分类时, Service 层把"该分类+其全部子分类"的 ID 都放进这个集合,
     * SQL 用 in 查询, 实现选一级分类时联动查出二级分类下的商品
     */
    @ExcelIgnore
    @TableField(exist = false)
    private List<Long> categoryIds;
    /*
     * 当前库存(全仓在库汇总, 非数据库字段)
     * Service 查完列表后联查 inventory 按 goods_id 汇总填充
     * @ExcelIgnore 不进导入导出: 库存是动态数据, 出现在导入模板里会误导用户填写
     */
    @ExcelIgnore
    @TableField(exist = false)
    private Integer totalQty;
    //可用库存(= 在库 - 冻结, 非数据库字段, 同上)
    @ExcelIgnore
    @TableField(exist = false)
    private Integer availableQty;
}