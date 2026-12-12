<script setup>
import { ref, reactive } from 'vue';


const tableData = [
  { date: '2016-05-03', name: 'Tom', address: 'No. 189, Grove St, Los Angeles', },
  { date: '2016-05-02', name: 'Tom', address: 'No. 189, Grove St, Los Angeles', },
  { date: '2016-05-04', name: 'Tom', address: 'No. 189, Grove St, Los Angeles', },
  { date: '2016-05-01', name: 'Tom', address: 'No. 189, Grove St, Los Angeles', },
]

const dialogTableVisible = ref(false)

const currentPage4 = ref(4)
const pageSize4 = ref(100)
const size = ref('small')
const background = ref(true)
const disabled = ref(false)

const handleSizeChange = (val) => {
  console.log(`每页${val}条数据`)
}

const handleCurrentChange = (val) => {
  console.log(`当前页码: ${val}`)
}

// 表单
const user = reactive({
  name: '',
  sex: '',
  birthday: '',
})
const onSubmit = () => {
  console.log(user)
}
</script>

<template>
  <div class="content">
    <p>按钮组件</p>
    <div class="button-row">
      <el-button>Default</el-button>
      <el-button type="primary">Primary</el-button>
      <el-button type="success">Success</el-button>
      <el-button type="info">Info</el-button>
      <el-button type="warning">Warning</el-button>
      <el-button type="danger">Danger</el-button>
    </div>
    <div class="button-row">
      <el-button plain>Plain</el-button>
      <el-button type="primary" plain>Primary</el-button>
      <el-button type="success" plain>Success</el-button>
      <el-button type="info" plain>Info</el-button>
      <el-button type="warning" plain>Warning</el-button>
      <el-button type="danger" plain>Danger</el-button>
    </div>

    <p>表格组件</p>
    <el-table :data="tableData" style="width: 100%">
      <el-table-column prop="date" label="Date" width="180" align="left" />
      <el-table-column prop="name" label="Name" width="180" align="center" />
      <el-table-column prop="address" label="Address" align="left" />
    </el-table>

    <p>分页组件</p>
    <el-pagination v-model:current-page="currentPage4" v-model:page-size="pageSize4" :page-sizes="[100, 200, 300, 400]"
      :size="size" :disabled="disabled" :background="background" layout="total, sizes, prev, pager, next, jumper"
      :total="400" @size-change="handleSizeChange" @current-change="handleCurrentChange" />

    <p>对话框组件</p>
    <el-button class="!ml-0" plain @click="dialogTableVisible = true">
      Open a Table nested Dialog
    </el-button>
    <el-dialog v-model="dialogTableVisible" title="Shipping address" width="800">
      <el-table :data="tableData">
        <el-table-column property="date" label="Date" width="150" />
        <el-table-column property="name" label="Name" width="200" />
        <el-table-column property="address" label="Address" />
      </el-table>
    </el-dialog>

    <p>表单组件</p>
    <el-form :inline="false" :model="user" class="demo-form-inline">
      <el-form-item label="姓名">
        <el-input v-model="user.name" placeholder="请输入姓名" clearable />
      </el-form-item>
      <el-form-item label="性别">
        <el-select v-model="user.sex" placeholder="请选择" clearable>
          <el-option label="男" value="1" />
          <el-option label="女" value="2" />
        </el-select>
      </el-form-item>
      <el-form-item label="生日">
        <el-date-picker v-model="user.birthday" type="date" placeholder="请选择" value-format="YYYY-MM-DD" />
      </el-form-item>
      <el-form-item>
        <el-button type="primary" @click="onSubmit">提交</el-button>
      </el-form-item>
    </el-form>
  </div>
</template>

<style scoped>
.content {
  margin: 100px auto;
}
</style>