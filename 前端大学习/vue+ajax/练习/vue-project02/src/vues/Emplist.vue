<script setup>
// 表单数据
import { reactive, ref, onMounted } from 'vue'
import axios from 'axios'
const emp = reactive({
  name: '',
  gender: '',
  job: '',
})

const tableData = ref([
  {
    name: '仙鹤',
    image: 'E:/下载/图片归档/美丽二次元/7.jpg',
    gender: 1,
    job: 3,
    entrydate: '2021-06-01',
    updatetime: '2023-07-01T00:00:00'
  }
])

// 查询
async function search() {
  const result = await axios.get(`https://web-server.itheima.net/emps/list?name=${emp.name}&gender=${emp.gender}&job=${emp.job}`)
  tableData.value = result.data.data
}
// 清空
function clear() {
  emp.name = ''
  emp.gender = ''
  emp.job = ''
  search()
}

onMounted(() => {
  search()
  console.log("资源挂载完成")
})
</script>

<template>
  <!-- 表单 -->
  <div class="container">
    <el-form :inline="true" :model="emp" class="demo-form-inline">
      <el-form-item label="姓名">
        <el-input v-model="emp.name" placeholder="请输入" clearable />
      </el-form-item>
      <el-form-item label="性别">
        <el-select v-model="emp.gender" placeholder="请选择" clearable style="width: 120px">
          <el-option label="男" value="1" />
          <el-option label="女" value="2" />
        </el-select>
      </el-form-item>
      <el-form-item label="职位">
        <el-select v-model="emp.job" placeholder="请选择" style="width: 120px">
          <el-option label="班主任" value="1" />
          <el-option label="讲师" value="2" />
          <el-option label="学工主管" value="3" />
          <el-option label="教研主管" value="4" />
          <el-option label="咨询师" value="5" />
        </el-select>
      </el-form-item>
      <el-form-item>
        <el-button type="primary" @click="search">查询</el-button>
        <el-button type="primary" @click="clear">清空</el-button>
      </el-form-item>
    </el-form>
    <!-- 表格 -->
    <el-table :data="tableData" style="width: 100%">
      <el-table-column prop="id" label="ID" width="180" align="center" />
      <el-table-column prop="name" label="姓名" width="180" align="center" />
      <el-table-column label="头像" width="180" align="center">
        <template #default="scope">
          <img :src="scope.row.image">
        </template>
      </el-table-column>
      <el-table-column prop="gender" label="性别" width="180" align="center">
        <template #default="scope">
          {{ scope.row.gender == 1 ? '男' : '女' }}
        </template>
      </el-table-column>
      <el-table-column prop="job" label="职位" width="180" align="center">
        <template #default="scope">
          <span v-if="scope.row.job == 1">班主任</span>
          <span v-else-if="scope.row.job == 2">讲师</span>
          <span v-else-if="scope.row.job == 3">学工主管</span>
          <span v-else-if="scope.row.job == 4">教研主管</span>
          <span v-else-if="scope.row.job == 5">咨询师</span>
          <span v-else>其他</span>
        </template>
      </el-table-column>
      <el-table-column prop="entrydate" label="入职日期" width="180" align="center" />
      <el-table-column prop="updatetime" label="更新时间" width="180" align="center" />
    </el-table>
  </div>
</template>

<style scoped>
.container {
  display: flex;
  flex-direction: column;
  justify-content: center; /* 垂直居中 */
  align-items: center;     /* 水平居中 */
  width: 90%;
  min-height: 100vh;        /* 提供垂直居中的空间 */
  margin: 20px auto;
}
</style>