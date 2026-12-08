package website.fairycrane.mapper;

import com.github.pagehelper.Page;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import website.fairycrane.pojo.Emp;
import website.fairycrane.pojo.EmpQueryParam;

import java.util.List;
import java.util.Map;

@Mapper
public interface EmpMapper {
    // 查询员工总记录数
    @Select("select count(*) from emp e left join dept d on e.dept_id = d.id")
    Long count();
    // 分页查询,使用PageHelper依赖
//    @Select("select e.*,d.name from emp e join dept d on e.dept_id = d.id\n" +
//            "    where e.name like '%阮%' and e.gender=1 and e.entry_date between '2010-01-01' and '2020-01-01'\n" +
//            "    order by e.update_time desc")
    Page<Emp> list(EmpQueryParam empQueryParam);

    // 保存员工基本信息
    // 使用Options注解，开启主键回调，返回主键id
    @Options(useGeneratedKeys = true, keyProperty = "id")
    @Insert("insert into emp(username, name, gender, phone, job, salary, image, entry_date, dept_id, create_time, update_time) " +
            "values (#{username}, #{name}, #{gender}, #{phone}, #{job}, #{salary}, #{image}, #{entryDate}, #{deptId}, #{createTime}, #{updateTime})")
    void insert(Emp emp);

    // 删除员工基本信息
    void deleteById(List<Integer> idList);

    // 根据id查询员工头像链接
    List<String> getImagesByIds(@Param("ids") List<Integer> ids);

    Emp getInfoById(Integer id);

    // 更新员工基本信息
    void update(Emp emp);

    // 统计员工职位人数
    List<Map<String,Object>> countEmpJobData();

    List<Map<String, Object>> countEmpGenderData();

    /*
    编写一个sql语句，根据账号密码查询员工id，用户名，密码，封装到emp
     */
    @Select("select id, username, name, password from emp where username = #{username} and password = #{password}")
    Emp selectInfoByUsernameAndPassword(Emp emp);
}