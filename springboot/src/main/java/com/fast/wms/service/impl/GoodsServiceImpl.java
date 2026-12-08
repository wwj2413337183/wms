package com.fast.wms.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fast.system.domain.AjaxResult;
import com.fast.wms.domain.Goods;
import com.fast.wms.domain.GoodsCategory;
import com.fast.wms.domain.Inventory;
import com.fast.wms.mapper.GoodsCategoryMapper;
import com.fast.wms.mapper.GoodsMapper;
import com.fast.wms.mapper.InventoryMapper;
import com.fast.wms.service.IGoodsService;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 商品 业务处理类
 */
@Service
public class GoodsServiceImpl implements IGoodsService {
    @Resource
    private GoodsMapper goodsMapper;
    //查子分类(分类联动查询)和按名称反查分类(导入)时都要用到商品分类表
    @Resource
    private GoodsCategoryMapper goodsCategoryMapper;
    //商品列表"当前库存/可用库存"列需要联查 inventory 汇总
    @Resource
    private InventoryMapper inventoryMapper;

    /**
     * 查询商品列表(不分页, 导出 Excel 时用)
     * @param goods 查询参数
     * @return 商品列表数据
     */
    @Override
    public List<Goods> selectGoodsList(Goods goods) {
        //查询前先把"选中分类+子分类"展开成 ID 集合, 支持按一级分类联动查询
        fillCategoryIds(goods);
        List<Goods> list = goodsMapper.selectGoodsList(goods);
        //查完顺手填充当前库存/可用库存(商品列表新增的库存列)
        fillStockQty(list);
        return list;
    }

    /**
     * 分页查询商品列表
     * @param page 分页对象
     * @param goods 查询参数
     * @return 分页结果
     */
    @Override
    public Page<Goods> selectGoodsList(Page<Goods> page, Goods goods) {
        fillCategoryIds(goods);
        Page<Goods> result = goodsMapper.selectGoodsList(page, goods);
        fillStockQty(result.getRecords());
        return result;
    }

    /**
     * 根据商品ID查询商品信息
     * @param goodsId 商品ID
     * @return 商品信息
     */
    @Override
    public Goods selectGoodsByGoodsId(Long goodsId) {
        return goodsMapper.selectById(goodsId);
    }

    /**
     * 新增商品
     * @param goods 表单参数
     * @return 是否新增成功
     */
    @Override
    public int insertGoods(Goods goods) {
        /*
         * 第一步: 校验商品编码是否已存在
         * 拿着表单里的编码去数据库查一遍, 查到了(不是 null)说明已有别的商品用了这个编码
         * 对应 SQL: where goods_code = ?
         */
        Goods exist = goodsMapper.selectOne(new QueryWrapper<Goods>()
                .eq("goods_code", goods.getGoodsCode()));
        if (exist != null) {
            throw new RuntimeException("商品编码'" + goods.getGoodsCode() + "'已存在");
        }

        /*
         * 第二步: 校验商品分类是否存在
         * 分类是外键性质的关联字段, 挂一个不存在的分类会变成"孤儿数据"
         */
        GoodsCategory category = goodsCategoryMapper.selectById(goods.getCategoryId());
        if (category == null) {
            throw new RuntimeException("商品分类不存在, 请重新选择");
        }

        /*
         * 第三步: 执行插入
         * 创建时间由数据库 DEFAULT CURRENT_TIMESTAMP 自动填充, 这里不用手动赋值
         */
        return goodsMapper.insert(goods);
    }

    /**
     * 修改商品
     * @param goods 表单参数
     * @return 是否修改成功
     */
    @Override
    public int updateGoods(Goods goods) {
        /*
         * 第一步: 校验商品编码是否已被"别人"占用
         * 修改时要多加一个 ne 条件(ne = not equal 不等于)把自己排除掉,
         * 否则用户没改编码时会误判成"编码重复"
         * 对应 SQL: where goods_code = ? and goods_id != ?
         */
        Goods exist = goodsMapper.selectOne(new QueryWrapper<Goods>()
                .eq("goods_code", goods.getGoodsCode())
                .ne("goods_id", goods.getGoodsId()));
        if (exist != null) {
            throw new RuntimeException("商品编码'" + goods.getGoodsCode() + "'已存在");
        }

        /*
         * 第二步: 校验商品分类是否存在(和新增同一套逻辑, 内联直查)
         */
        GoodsCategory category = goodsCategoryMapper.selectById(goods.getCategoryId());
        if (category == null) {
            throw new RuntimeException("商品分类不存在, 请重新选择");
        }

        //第三步: 执行更新(updateById 只更新不为 null 的字段)
        return goodsMapper.updateById(goods);
    }

    /**
     * 删除商品
     * @param goodsIds 商品ID数组
     * @return 是否删除成功
     */
    @Override
    public int deleteGoodsByGoodsIds(Long[] goodsIds) {
        return goodsMapper.deleteBatchIds(Arrays.asList(goodsIds));
    }

    /**
     * 导入商品(逐行校验, 错误行跳过, 合法行入库)
     *
     * 注意: 这里刻意不加 @Transactional
     * 因为"部分成功、部分失败"就是本功能想要的结果(错误行跳过, 合法行照常入库)
     * 如果加了事务, 一行失败就会把已插入的合法行全部回滚, 反而达不到目的
     */
    @Override
    public AjaxResult importGoods(List<Goods> list) {
        //Excel 里一条数据都没有, 直接告诉用户模板是空的
        if (list == null || list.isEmpty()) {
            throw new RuntimeException("导入失败, Excel 中没有数据, 请先填写商品信息");
        }

        //存放每一行的失败原因(如 "第3行: 商品编码不能为空"), 最后一起返回给前端展示
        ArrayList<String> errors = new ArrayList<>();
        //存放已经通过校验的编码, 用来检查"文件内部"的编码重复(不用查数据库, 内存里比对)
        Set<String> codes = new HashSet<>();
        //成功插入的条数
        int success = 0;

        for (int i = 0; i < list.size(); i++) {
            Goods goods = list.get(i);
            //Excel 行号 = i + 2(第1行是表头, 数据从第2行开始, i从0数所以加2), 提示用户时好定位
            int row = i + 2;

            //校验1: 商品编码必填
            if (goods.getGoodsCode() == null || goods.getGoodsCode().trim().isEmpty()) {
                errors.add("第" + row + "行: 商品编码不能为空");
                continue; //这一行跳过, 继续看下一行
            }
            //校验2: 商品名称必填
            if (goods.getGoodsName() == null || goods.getGoodsName().trim().isEmpty()) {
                errors.add("第" + row + "行: 商品名称不能为空");
                continue;
            }
            //校验3: 商品分类必填(Excel 里填的是分类名称, 读进 categoryName 字段)
            if (goods.getCategoryName() == null || goods.getCategoryName().trim().isEmpty()) {
                errors.add("第" + row + "行: 商品分类不能为空");
                continue;
            }
            //校验4: 文件内部编码不能重复(set.add 返回 false 说明这个编码已经出现过)
            if (!codes.add(goods.getGoodsCode().trim())) {
                errors.add("第" + row + "行: 商品编码'" + goods.getGoodsCode() + "'在文件中重复");
                continue;
            }
            /*
             * 校验5: 编码不能和数据库里已有的重复(和新增页面的校验同一套逻辑)
             */
            Goods exist = goodsMapper.selectOne(new QueryWrapper<Goods>()
                    .eq("goods_code", goods.getGoodsCode().trim()));
            if (exist != null) {
                errors.add("第" + row + "行: 商品编码'" + goods.getGoodsCode() + "'已存在于系统");
                continue;
            }
            /*
             * 校验6: 按"分类名称"反查分类ID
             * 用户在 Excel 里填的是分类名称(比填数字 ID 友好得多), 系统帮他翻译成 category_id
             * 用 selectList 而不是 selectOne: 同名分类可能存在多条, selectOne 查到多条会直接抛异常
             */
            List<GoodsCategory> categories = goodsCategoryMapper.selectList(new QueryWrapper<GoodsCategory>()
                    .eq("category_name", goods.getCategoryName().trim()));
            if (categories.isEmpty()) {
                errors.add("第" + row + "行: 商品分类'" + goods.getCategoryName() + "'不存在, 请先在商品分类中维护");
                continue;
            }
            //同名分类取第一条匹配(正常情况下分类名不会重复)
            goods.setCategoryId(categories.get(0).getCategoryId());

            //全部校验通过: 清理编码前后空格, 插入数据库(创建时间由数据库默认填充)
            goods.setGoodsCode(goods.getGoodsCode().trim());
            goodsMapper.insert(goods);
            success++;
        }

        //组装返回结果: msg 是统计信息, errors 是失败明细(前端弹窗展示)
        AjaxResult ajax = AjaxResult.success("导入完成: 成功" + success + "条, 失败" + errors.size() + "条");
        ajax.put("errors", errors);
        return ajax;
    }

    /**
     * 把查询参数里的 categoryId 展开成"本分类+全部子分类"的 ID 集合
     * 原理: 用户在下拉里选了"电子产品"(一级分类)时, 期望看到它下面"手机配件""电子元器件"等
     * 二级分类的商品也一起列出来, 所以查询前先把这棵子树的 ID 都收集起来交给 SQL 做 in 查询
     */
    private void fillCategoryIds(Goods goods) {
        //没选分类就不加这个条件(查全部)
        if (goods.getCategoryId() == null) {
            return;
        }
        ArrayList<Long> categoryIds = new ArrayList<>();
        //自己排第一
        categoryIds.add(goods.getCategoryId());
        //查出直接子分类(parent_id=自己), 把它们的 ID 也加进集合(本系统分类为两级结构, 查一层即可)
        List<GoodsCategory> children = goodsCategoryMapper.selectList(new QueryWrapper<GoodsCategory>()
                .eq("parent_id", goods.getCategoryId()));
        for (GoodsCategory child : children) {
            categoryIds.add(child.getCategoryId());
        }
        goods.setCategoryIds(categoryIds);
    }

    /**
     * 为列表里的商品填充当前库存/可用库存(全仓汇总)
     * 一次 in 查询把本页所有商品的库存汇总查回来, 按商品 ID 回填, 避免逐商品查库
     */
    private void fillStockQty(List<Goods> list) {
        if (list == null || list.isEmpty()) {
            return;
        }
        //收集本页全部商品 ID
        ArrayList<Long> goodsIds = new ArrayList<>();
        for (Goods goods : list) {
            goodsIds.add(goods.getGoodsId());
        }
        List<Inventory> sums = inventoryMapper.selectInventorySumByGoodsIds(goodsIds);
        //goodsId → 汇总记录 的映射, 方便下面按商品回填
        HashMap<Long, Inventory> sumMap = new HashMap<>();
        for (Inventory sum : sums) {
            sumMap.put(sum.getGoodsId(), sum);
        }
        for (Goods goods : list) {
            Inventory sum = sumMap.get(goods.getGoodsId());
            //没查到汇总说明该商品还没产生过库存, 显示 0
            goods.setTotalQty(sum != null ? sum.getTotalQty() : 0);
            goods.setAvailableQty(sum != null ? sum.getAvailableQty() : 0);
        }
    }
}