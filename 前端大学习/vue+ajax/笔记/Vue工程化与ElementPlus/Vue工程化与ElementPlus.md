# Vue 工程化与 Element Plus

> 第十二章。依据《15. 前端Web实战(Vue工程化+ElementPlus)》51 页及 vue-project2 示例整理。课程是 Vue 3、Vite、Element Plus 路线，非 Vue 2 / Element UI。示例文件名与上下文均在代码前说明，未实际安装依赖或启动项目。

[返回前端导航](../../前端课程导航.md) · [已有 Vue/Ajax 基础](../vue+ajax.md) · [下一章：Tlias 前端实战](../Tlias前端实战/Tlias前端实战.md)

## 导航

- [1. 从页面脚本到工程化](#s01)
- [2. Node、npm 与创建项目](#s02)
- [3. 从入口到单文件组件](#s03)
- [4. Options API 与 Composition API](#s04)
- [5. 安装与注册 Element Plus](#s05)
- [6. 表格：数组映射为行，prop 映射为列](#s06)
- [7. 分页：总量、当前页、页大小](#s07)
- [8. 对话框与表单校验](#s08)
- [9. 综合列表页的实现顺序](#s09)
- [10. 课件对应与复习](#s10)

<a id="s01"></a>

## 1. 从页面脚本到工程化

Vue 以响应式数据驱动界面，生态中的 Vue Router 负责路由，Pinia 负责共享状态，Vite 提供开发与构建工具。它们各有职责，不是 Vue 核心自动包含的全部功能。课件提及 Vuex、Webpack 用于了解历史与生态，本章主线使用 Vue 3 与 Vite。

工程化把模块拆分、组件复用、代码规范和构建流程固定下来：JS 模块管理逻辑，组件组合界面，统一目录与编码约定，开发服务器/构建器处理依赖与产物。

<a id="s02"></a>

## 2. Node、npm 与创建项目

Node.js 是 JavaScript 运行环境，npm 是包管理工具。浏览器运行前端页面；本地 Node 主要运行开发与构建工具，并不表示访问者也需安装 Node。

在本机终端执行的课程命令：

```shell
node -v
npm -v
npm create vue@3.3.4
cd vue-project
npm install
npm run dev
```

`npm create vue@3.3.4` 指定的是 **create-vue 脚手架版本**，不是锁定 Vue 核心为 3.3.4。按提示填写项目名，课程选择 JavaScript，并根据当节需要选择 Router 等；TypeScript、JSX、Pinia、Vitest、端到端测试、ESLint 是不同选项，不必一律全选。

实际 Node 版本应与项目 `package.json` 中 engines、所用 Vite/脚手架版本兼容；不要把旧课件安装包视为所有新项目的通用环境。开发地址以终端输出为准，5173 被占用时端口可能变化。

| 文件/目录 | 作用 |
| --- | --- |
| package.json | 依赖声明、脚本、工程信息 |
| package-lock.json | npm 依赖解析结果，宜与项目共同保存 |
| node_modules | 安装的依赖，不手动修改内部源码 |
| index.html | Vite 工程入口 HTML |
| public | 不经模块导入处理的公共静态资源 |
| src/main.js | 创建应用、安装插件、挂载 |
| src/App.vue | 根组件 |
| src/components | 可复用组件 |
| src/assets | 参与构建处理的资源 |
| vite.config.js | Vite 插件、别名、开发代理等配置 |

克隆/拷贝已有工程后，先看其 scripts 和锁文件；不要重新生成项目覆盖已有源码。

<a id="s03"></a>

## 3. 从入口到单文件组件

![Vue 工程入口与组件](assets/Vue-01-工程入口.svg)

`index.html` 中有 `<div id="app"></div>` 和引入 `/src/main.js` 的模块脚本。`src/main.js`：

```javascript
import { createApp } from 'vue'
import App from './App.vue'

createApp(App).mount('#app')
```

`.vue` 单文件组件 SFC 由 script、template、style 组成。脚本定义状态与行为，模板表达结构，style 表达样式；`scoped` 将样式作用域限制在组件相关节点，不是独立 Shadow DOM。

```vue
<!-- src/App.vue：完整的最小计数组件 -->
<script setup>
import { ref } from 'vue'
const count = ref(0)
const increase = () => { count.value++ }
</script>

<template>
  <button @click="increase">点击了 {{ count }} 次</button>
</template>

<style scoped>
button { color: #346e9d; }
</style>
```

<a id="s04"></a>

## 4. Options API 与 Composition API

| 项目 | Options API | Composition API / script setup |
| --- | --- | --- |
| 状态 | data 返回对象 | ref、reactive |
| 行为 | methods | 普通函数 |
| 挂载回调 | mounted | onMounted |
| 访问方式 | `this.count` | JS 中 `count.value`（ref） |
| 代码组织 | 按选项分组 | 按关联逻辑组合 |

两种风格都能实现同样页面。`script setup` 中不要使用 Options API 的 `this`。顶层 ref 在常见模板绑定中会自动解包，JS 中仍需 `.value`；数组、集合等嵌套情形不能无条件套用模板解包规则。参见 [Vue 响应式基础](https://vuejs.org/guide/essentials/reactivity-fundamentals.html)。

课程“用户列表加载”对应 `onMounted → 请求 → 更新数组 → 模板重新渲染`。下面是补全错误处理后的组件模板，假设 `/api/users` 返回课程式 `{code,msg,data:[...]}`，**此地址是示范契约，需要接入自己的真实接口或 Mock**：

```vue
<script setup>
import { onMounted, ref } from 'vue'
import axios from 'axios'
const users = ref([])
const error = ref('')
const load = async () => {
  try {
    const { data: body } = await axios.get('/api/users')
    if (body.code !== 1) throw new Error(body.msg || '查询失败')
    users.value = body.data
  } catch (e) {
    error.value = e.message || '网络异常'
  }
}
onMounted(load)
</script>
<template>
  <p v-if="error">{{ error }}</p>
  <table v-else>
    <thead><tr><th>姓名</th><th>性别</th></tr></thead>
    <tbody><tr v-for="user in users" :key="user.id">
      <td>{{ user.name }}</td><td>{{ user.gender === 1 ? '男' : '女' }}</td>
    </tr></tbody>
  </table>
</template>
```

Axios 需要先 `npm install axios`。gender 的映射依接口约定，未知/空值应在业务组件中单独处理，不能全部当女性。

<a id="s05"></a>

## 5. 安装与注册 Element Plus

Element Plus 面向 Vue 3；不要把 Vue 2 的 Element UI 安装、导入代码混进来。课程固定版本示例：

```shell
npm install element-plus@2.4.4 --save
```

课件中的长横线 `–save` 应改成 ASCII 双短横线 `--save`。以下 `src/main.js` 是全量导入方案：

```javascript
import { createApp } from 'vue'
import ElementPlus from 'element-plus'
import zhCn from 'element-plus/es/locale/lang/zh-cn'
import 'element-plus/dist/index.css'
import App from './App.vue'

createApp(App).use(ElementPlus, { locale: zhCn }).mount('#app')
```

中文 locale 影响组件内置文案；页面自己写的字段名仍需自己处理。图标属于额外包/导入，不因写一个图标名就自动可用。

<a id="s06"></a>

## 6. 表格：数组映射为行，prop 映射为列

```vue
<el-table :data="rows" border>
  <el-table-column type="index" label="序号" width="70" />
  <el-table-column prop="name" label="姓名" />
  <el-table-column label="性别">
    <template #default="{ row }">
      {{ row.gender === 1 ? '男' : row.gender === 2 ? '女' : '未知' }}
    </template>
  </el-table-column>
  <el-table-column label="操作">
    <template #default="{ row }">
      <el-button @click="edit(row.id)">编辑</el-button>
    </template>
  </el-table-column>
</el-table>
```

此模板依赖 script 中的 `rows` 数组和 `edit` 方法。`prop="name"` 是字段名；`:data="rows"` 是动态传入数组。作用域插槽 `row` 指当前行，不能在所有行使用固定 id。

<a id="s07"></a>

## 7. 分页：总量、当前页、页大小

```vue
<el-pagination
  v-model:current-page="page"
  v-model:page-size="pageSize"
  :page-sizes="[5, 10, 20, 50]"
  :total="total"
  layout="total, sizes, prev, pager, next, jumper"
  @current-change="load"
  @size-change="changeSize"
/>
```

`total` 是全部符合条件的记录数，不是当前页数组长度。修改查询条件或 pageSize 后一般回到第一页；事件与 watch 二选一组织刷新，避免一次操作重复发两次相同请求。后端响应常为 `{total,rows}`，具体见实战章。

<a id="s08"></a>

## 8. 对话框与表单校验

`el-dialog v-model` 绑定显示状态；`el-form :model` 提供表单数据，内部输入用 `v-model` 修改字段；`rules` 定义规则，`el-form-item prop` 必须与 model 字段相匹配，ref 才能调用 validate。

```vue
<!-- 独立表单演示，可放 src/App.vue -->
<script setup>
import { ref } from 'vue'
const visible = ref(false)
const formRef = ref()
const form = ref({ name: '' })
const rules = {
  name: [
    { required: true, message: '请输入名称', trigger: 'blur' },
    { min: 2, max: 10, message: '长度为 2—10', trigger: 'blur' }
  ]
}
const save = async () => {
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return
  // 此处接真实保存接口，成功后再关闭并刷新
  visible.value = false
}
</script>
<template>
  <el-button @click="visible = true">新增</el-button>
  <el-dialog v-model="visible" title="新增" width="500px">
    <el-form ref="formRef" :model="form" :rules="rules" label-width="80px">
      <el-form-item label="名称" prop="name">
        <el-input v-model="form.name" />
      </el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="visible = false">取消</el-button>
      <el-button type="primary" @click="save">保存</el-button>
    </template>
  </el-dialog>
</template>
```

弹窗首次打开前，表单组件可能尚未挂载，不能无条件调用 `formRef.value.resetFields()`。可打开后 `await nextTick()` 再操作 ref；共享新增/修改弹窗时，显式构造本次数据并 clearValidate，避免上次回显残留。校验只改善前端体验，后端仍需验证。参见 [Element Plus Form](https://element-plus.org/en-US/component/form.html)。

<a id="s09"></a>

## 9. 综合列表页的实现顺序

先写查询区、按钮区、表格、分页的静态布局；再定义响应式状态与查询参数；最后接接口。搜索重置页码，成功响应写入 rows/total；新增/修改成功刷新列表，失败保留输入并提示。不要手动修改 DOM 来同步表格。

完整业务组合见 [Tlias 前端实战](../Tlias前端实战/Tlias前端实战.md)，其中包含 Axios 封装、请求错误处理、部门弹窗及员工分页。

<a id="s10"></a>

## 10. 课件对应与复习

| 页码 | 本文位置 |
| --- | --- |
| 1—10 | Vue 生态、工程化 |
| 11—20 | 环境、脚手架、项目结构 |
| 21—24 | 入口与 SFC |
| 25—30 | API 风格、生命周期、用户列表 |
| 31—36 | Element Plus 安装与注册 |
| 37—48 | 表格、分页、对话框、表单 |
| 49—51 | 综合页面与总结 |

自测：create-vue 的版本等于 Vue 版本吗？为什么 JS 中用 ref.value 而模板里通常不写？total 为什么不能等于 rows.length？表单 prop 与 model 有何关系？
