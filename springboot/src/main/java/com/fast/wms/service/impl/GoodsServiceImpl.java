package com.fast.wms.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fast.system.domain.AjaxResult;
import com.fast.wms.domain.Goods;
import com.fast.wms.domain.GoodsCategory;
import com.fast.wms.mapper.GoodsCategoryMapper;
import com.fast.wms.mapper.GoodsMapper;
import com.fast.wms.service.IGoodsService;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;

import java.util.*;

/**
 * 商品 业务实现类
 */
@Service
public class GoodsServiceImpl implements IGoodsService {
    @Resource
    private GoodsMapper goodsMapper;

    @Resource
    private GoodsCategoryMapper goodsCategoryMapper;

    /**
     * 分页查询商品列表
     * @param page 分页对象
     * @param goods 查询参数
     * @return 分页结果
     */
    @Override
    public Page<Goods> selectGoodsList(Page<Goods> page, Goods goods) {
        fillCategoryIds(goods);
        return goodsMapper.selectGoodsList(page, goods);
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
        //校验商品编码是否在数据库中已存在
        Goods exist = goodsMapper.selectOne(new QueryWrapper<Goods>()
                .eq("goods_code", goods.getGoodsCode()));
        if (exist != null) {
            throw new RuntimeException("商品编码" + goods.getGoodsCode()+ "已存在");
        }

        //校验商品分类是否存在
        GoodsCategory category = goodsCategoryMapper.selectById(goods.getCategoryId());
        if (category == null) {
            throw new RuntimeException("商品分类不存在, 请重新选择");
        }

        //执行插入
        return goodsMapper.insert(goods);
    }

    /**
     * 修改商品
     * @param goods 表单参数
     * @return 是否修改成功
     */
    @Override
    public int updateGoods(Goods goods) {
        //校验商品编码是否在数据库中已存在, 但是排除自己
        Goods exist = goodsMapper.selectOne(new QueryWrapper<Goods>()
                .eq("goods_code", goods.getGoodsCode())
                .ne("goods_id", goods.getGoodsId()));
        if (exist != null) {
            throw new RuntimeException("商品编码" + goods.getGoodsCode()+ "已存在");
        }

        //校验商品分类是否存在
        GoodsCategory category = goodsCategoryMapper.selectById(goods.getCategoryId());
        if (category == null) {
            throw new RuntimeException("商品分类不存在, 请重新选择");
        }

        //执行更新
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
     * 不分页查询列表
     * @param goods 查询条件
     * @return 列表数据
     */
    @Override
    public List<Goods> selectGoodsList(Goods goods) {
        fillCategoryIds(goods);
        return goodsMapper.selectGoodsList(goods);
    }

    /**
     * 导入商品Excel
     * @param list 从excel文件中读取到的商品列表
     * @return 是否导入成功, 如果失败就返回失败明细
     */
    @Override
    public AjaxResult importGoods(List<Goods> list) {
        //如果在表中没有数据, 就直接告诉用户模板是空的
        if (list == null || list.isEmpty()) {
            throw new RuntimeException("导入失败, excel中没有数据");
        }
        //存放每一行的失败原因(比如: 第3行: 商品编码不能为空), 最后一期返回给前端显示
        ArrayList<String> errors = new ArrayList<>();

        //存放已经通过校验的编码, 用来检查"文件内部"的编码重复
        Set<String> codes = new HashSet<>();

        //成功插入的条数
        int success = 0;

        for (int i = 0; i < list.size(); i++) {
            Goods goods = list.get(i);
            //excel 行号 = i + 2(第一行是表头, 数据是从第二行开始的, i从0数所以加2)
            int row = i + 2;

            //商品编码必须填
            if (goods.getGoodsCode() == null || goods.getGoodsCode().trim().isEmpty()) {
                errors.add("第" + row + "行: 商品编码不能为空");
                continue; //这一行跳过, 继续看下一行
            }
            //商品名称必须填
            if (goods.getGoodsName() == null || goods.getGoodsName().trim().isEmpty()) {
                errors.add("第" + row + "行: 商品名称不能为空");
                continue; //这一行跳过, 继续看下一行
            }
            //商品分类必须填
            if (goods.getCategoryName() == null || goods.getCategoryName().trim().isEmpty()) {
                errors.add("第" + row + "行: 商品分类不能为空");
                continue; //这一行跳过, 继续看下一行
            }
            //文件内部商品编码不能重复
            if (!codes.add(goods.getGoodsCode().trim())) {
                errors.add("第" + row + "行: 商品编码" + goods.getGoodsCode() + "在文件中重复了");
                continue;
            }
            //编码不能和数据库中已经有的编码重复
            Goods exist = goodsMapper.selectOne(new QueryWrapper<Goods>()
                    .eq("goods_code", goods.getGoodsCode().trim()));
            if (exist != null) {
                errors.add("第" + row + "行: 商品编码" + goods.getGoodsCode() + "已存在于系统中");
                continue;
            }
            //校验按分类名称反差分类ID
            List<GoodsCategory> categories = goodsCategoryMapper.selectList(new QueryWrapper<GoodsCategory>()
                    .eq("category_name", goods.getCategoryName().trim()));
            if (categories.isEmpty()) {
                errors.add("第" + row + "行: 商品分类" + goods.getCategoryName() + "不存在, 请先在商品分类中维护");
                continue;
            }

            //同名分类取第一条匹配
            goods.setCategoryId(categories.get(0).getCategoryId());

            //校验通过: 清理一下编码前后的空格,  插入进数据库中
            goods.setGoodsCode(goods.getGoodsCode().trim());
            goodsMapper.insert(goods);
            success++;
        }

        //封装一下返回结果: msg是统计信息, errors是失败明细(前端展示)
        AjaxResult ajax = AjaxResult.success("导入完成: 成功" + success + "条, 失败" + errors.size() + "条");
        ajax.put("errors", errors);
        return ajax;
    }

    /**
     * 把查询参数里的 categoryId 展开成"本分类+全部子分类"的ID集合
     */
    private void fillCategoryIds(Goods goods) {
        //如果没选分类就不加这个条件(查全部)
        if (goods.getCategoryId() == null) {
            return;
        }
        ArrayList<Long> categoryIds = new ArrayList<>();
        //自己排第一
        categoryIds.add(goods.getCategoryId());
        //查询出来直接的子分类(父ID=自己), 把它们的ID也加进集合中
        List<GoodsCategory> children = goodsCategoryMapper.selectList(new QueryWrapper<GoodsCategory>()
                .eq("parent_id", goods.getCategoryId()));
        for (GoodsCategory child : children) {
            categoryIds.add(child.getCategoryId());
        }
        goods.setCategoryIds(categoryIds);
    }

}