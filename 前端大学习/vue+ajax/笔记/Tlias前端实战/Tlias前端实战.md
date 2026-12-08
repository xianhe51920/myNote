# Tlias 前端实战

> 第十三章。合并《16/17/18. 前端Web实战(Tlias案例)》39＋23＋30 页，结合配套 lesson-code、完整功能前端工程及接口文档整理。课程依赖范围：Vue ^3.2.38、Vue Router ^4.1.5、Axios ^1.7.2、Element Plus ^2.4.4、Vite ^3.0.9；具体安装结果取决于锁文件。以下按 JavaScript / script setup 编写，未实际启动前后端联调。

[返回前端导航](../../前端课程导航.md) · [前置：Vue 工程化](../Vue工程化与ElementPlus/Vue工程化与ElementPlus.md) · [后端 Tlias](../../../../Backend%20Web%20Fundamentals/笔记/Tlias系统/Tlias系统.md) · [Linux 部署](../../../../项目部署/笔记/Linux/Linux.md)

## 导航

- [1. 开发模式与任务边界](#s01)
- [2. 页面结构与嵌套路由](#s02)
- [3. Axios、开发代理与响应约定](#s03)
- [4. 部门管理：查、新增、修改、删除](#s04)
- [5. 员工列表：条件、日期与分页](#s05)
- [6. 员工新增与修改](#s06)
- [7. 员工单删与批量删除](#s07)
- [8. 登录、路由检查与退出](#s08)
- [9. 自学练习与完整源码扩展](#s09)
- [10. 打包与 Nginx 部署](#s10)
- [11. 联调检查与课件对应](#s11)

<a id="s01"></a>

## 1. 开发模式与任务边界

前后端分离按“需求/原型 → 接口定义 → 并行开发 → 各自测试 → 联调”进行。接口文档约定 URL、方法、请求格式、字段类型、返回结构及错误语义。Mock 用于前端先行开发，不意味着与真实后端已经联调通过。

主讲内容为整体布局、部门管理、员工管理、登录/退出与构建部署。班级和学员管理在末尾列为自学练习；配套完整源码还提供统计报表、日志等，本笔记会标明它们属于扩展参考。

![开发代理与上线代理](assets/Tlias前端-01-代理链路.svg)

<a id="s02"></a>

## 2. 页面结构与嵌套路由

`App.vue` 只保留顶层 `<router-view />`。顶层路由把登录页与 Layout 分开；Layout 内的第二个 router-view 用来显示部门、员工等子页面。

`src/router/index.js`（最小路由表；页面文件需按路径存在）：

```javascript
import { createRouter, createWebHistory } from 'vue-router'
import Layout from '@/views/layout/index.vue'
import Login from '@/views/login/index.vue'
import Dept from '@/views/dept/index.vue'
import Emp from '@/views/emp/index.vue'

const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),
  routes: [
    { path: '/login', component: Login },
    { path: '/', component: Layout, redirect: '/dept', children: [
      { path: 'dept', component: Dept },
      { path: 'emp', component: Emp }
    ] }
  ]
})
export default router
```

`main.js` 在已有 Vue/Element Plus 初始化中 `.use(router)`。Layout 模板核心：

```vue
<el-container class="layout">
  <el-header>Tlias 智能学习辅助系统</el-header>
  <el-container>
    <el-aside width="200px">
      <el-menu router :default-active="$route.path">
        <el-menu-item index="/dept">部门管理</el-menu-item>
        <el-menu-item index="/emp">员工管理</el-menu-item>
      </el-menu>
    </el-aside>
    <el-main><router-view /></el-main>
  </el-container>
  <el-footer>课程练习系统</el-footer>
</el-container>
```

`router-link` 也可导航；menu 的 router 模式根据 index 作为路由地址。嵌套路由的两个出口不能漏掉一个，否则 URL 改变但主区域没有页面。`createWebHistory` 上线需要服务器回退到 index.html，见第 10 节。

<a id="s03"></a>

## 3. Axios、开发代理与响应约定

### 3.1 Vite 只负责开发阶段代理

`vite.config.js`，与课程路径别名一致：

```javascript
import { fileURLToPath, URL } from 'node:url'
import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'

export default defineConfig({
  plugins: [vue()],
  resolve: { alias: { '@': fileURLToPath(new URL('./src', import.meta.url)) } },
  server: {
    proxy: {
      '/api': {
        target: 'http://localhost:8080',
        changeOrigin: true,
        rewrite: path => path.replace(/^\/api/, '')
      }
    }
  }
})
```

浏览器请求当前前端站点 `/api/depts`，开发服务器转发后端 `/depts`。修改代理后通常需要重启开发服务。`server.proxy` 不会随 dist 上线成为服务器代理，生产环境另配 Nginx。依据 [Vite server 配置](https://vite.dev/config/server-options.html)。

### 3.2 统一请求实例与 token

先把存储访问集中到 `src/utils/auth.js`，兼容没有记录和 JSON 损坏的情况：

```javascript
const KEY = 'loginUser'
export function readLoginUser() {
  try { return JSON.parse(localStorage.getItem(KEY) || 'null') }
  catch { localStorage.removeItem(KEY); return null }
}
export const saveLoginUser = user => localStorage.setItem(KEY, JSON.stringify(user))
export const clearLoginUser = () => localStorage.removeItem(KEY)
```

`src/utils/request.js`。本笔记统一约定：成功返回**业务体** `{code,msg,data}`，不会再保留 Axios 的 response 外层。

```javascript
import axios from 'axios'
import { readLoginUser, clearLoginUser } from './auth'

const request = axios.create({ baseURL: '/api', timeout: 15000 })
request.interceptors.request.use(config => {
  const token = readLoginUser()?.token
  if (token && config.url !== '/login') config.headers.token = token
  return config
})
request.interceptors.response.use(response => {
  const body = response.data
  if (body.code !== 1) return Promise.reject(new Error(body.msg || '业务处理失败'))
  return body
}, error => {
  if (error.response?.status === 401) {
    clearLoginUser()
    if (window.location.pathname !== '/login') window.location.replace('/login')
  }
  return Promise.reject(error)
})
export default request
```

调用端使用 `body.data`，不能再写 `body.data.data`。断网时可能没有 `error.response`，需可选链保护。上面页面跳转针对根路径部署；部署到子目录应结合 BASE_URL/router.base 调整。不要在控制台输出 token。业务错误统一拒绝后，页面负责提示；避免拦截器和页面重复弹窗。

**课程方案说明：**localStorage 可跨刷新保存字符串，但页面脚本可读取它，XSS 可能窃取令牌；“存在 token”不能替代服务端认证。笔记沿用课程方案，其他存储/刷新令牌机制应单独设计，不把它称为绝对安全。

### 3.3 API 层

`src/api/dept.js`：

```javascript
import request from '@/utils/request'
export const queryAllApi = () => request.get('/depts')
export const queryInfoApi = id => request.get(`/depts/${id}`)
export const addDeptApi = data => request.post('/depts', data)
export const updateDeptApi = data => request.put('/depts', data)
export const deleteDeptApi = id => request.delete('/depts', { params: { id } })
```

`src/api/emp.js`：

```javascript
import request from '@/utils/request'
export const queryPageApi = params => request.get('/emps', { params })
export const queryInfoApi = id => request.get(`/emps/${id}`)
export const addEmpApi = data => request.post('/emps', data)
export const updateEmpApi = data => request.put('/emps', data)
export const deleteEmpApi = ids => request.delete('/emps', { params: { ids: ids.join(',') } })
export const queryAllApi = () => request.get('/emps/list')
```

用 params 让 Axios 编码查询参数，避免字符串插值把 `undefined`、中文或特殊字符拼错。删除部门是 `/depts?id=...`；删除员工是 `/emps?ids=1,2`，与详情 GET `/emps/{id}` 不同。

<a id="s04"></a>

## 4. 部门管理：查、新增、修改、删除

### 4.1 列表与表格

页面挂载调用 queryAll，成功把 `body.data` 写入数组，表格列显示 name、updateTime，操作按钮传当前行 id。下述为 `src/views/dept/index.vue` 的 **script setup 核心**，配合第十二章表格、弹窗模板使用：

```javascript
import { ref, onMounted, nextTick } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { queryAllApi, queryInfoApi, addDeptApi,
         updateDeptApi, deleteDeptApi } from '@/api/dept'

const rows = ref([])
const visible = ref(false)
const saving = ref(false)
const formRef = ref()
const form = ref({ name: '' })
const rules = { name: [
  { required: true, message: '请输入部门名称', trigger: 'blur' },
  { min: 2, max: 10, message: '长度为 2—10', trigger: 'blur' }
] }
const showError = e => ElMessage.error(e.message || '请求失败')
const load = async () => {
  try { rows.value = (await queryAllApi()).data }
  catch (e) { showError(e) }
}
const openAdd = async () => {
  form.value = { name: '' }
  visible.value = true
  await nextTick()
  formRef.value?.clearValidate()
}
const openEdit = async id => {
  try {
    form.value = { ...(await queryInfoApi(id)).data }
    visible.value = true
    await nextTick()
    formRef.value?.clearValidate()
  } catch (e) { showError(e) }
}
const save = async () => {
  if (saving.value) return
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return
  saving.value = true
  try {
    if (form.value.id == null) await addDeptApi(form.value)
    else await updateDeptApi(form.value)
    ElMessage.success('保存成功')
    visible.value = false
    await load()
  } catch (e) { showError(e) }
  finally { saving.value = false }
}
const remove = async id => {
  try { await ElMessageBox.confirm('确认删除这个部门？', '提示', { type: 'warning' }) }
  catch { return } // 取消确认框是正常操作
  try {
    await deleteDeptApi(id)
    ElMessage.success('删除成功')
    await load()
  } catch (e) { showError(e) }
}
onMounted(load)
```

模板连接点：`:data="rows"`、`@click="openAdd"`、`@click="openEdit(row.id)"`、`@click="remove(row.id)"`；弹窗 `v-model="visible"`，表单 `ref="formRef" :model="form" :rules="rules"`，字段 `prop="name"`；保存按钮 `:loading="saving" @click="save"`。

修改先 GET 回显，再 PUT 保存；新增 POST。同一个弹窗复用时，不能把旧 id 留到新增状态。已有员工的部门删除约束由后端决定，失败应展示业务信息，不应先从本地数组永久删除。

<a id="s05"></a>

## 5. 员工列表：条件、日期与分页

查询参数：name、gender、begin、end、page、pageSize；响应 data 为 `{total,rows}`。查询状态可保留日期范围数组，但发给后端需拆成起止日期字符串。

以下代码属于员工页 script，API 的 import、错误提示按部门页方式补入：

```javascript
const search = ref({ name: '', gender: undefined, date: [] })
const page = ref(1)
const pageSize = ref(10)
const total = ref(0)
const rows = ref([])
const loading = ref(false)
let latestRequest = 0

const load = async () => {
  const serial = ++latestRequest
  loading.value = true
  const dates = Array.isArray(search.value.date) ? search.value.date : []
  const params = {
    name: search.value.name || undefined,
    gender: search.value.gender,
    begin: dates[0] || undefined, end: dates[1] || undefined,
    page: page.value, pageSize: pageSize.value
  }
  try {
    const body = await queryPageApi(params)
    if (serial !== latestRequest) return
    rows.value = body.data.rows
    total.value = body.data.total
  } catch (e) {
    if (serial === latestRequest) ElMessage.error(e.message || '查询失败')
  } finally {
    if (serial === latestRequest) loading.value = false
  }
}
const searchNow = () => { page.value = 1; load() }
const resetSearch = () => {
  search.value = { name: '', gender: undefined, date: [] }
  searchNow()
}
const changeSize = () => { page.value = 1; load() }
onMounted(load)
```

模板日期控件需 `type="daterange" value-format="YYYY-MM-DD"`；不指定 value-format 可能拿到 Date 而不是接口需要的日期文本。清空时可能变为 null，不能直接 `newValue.length`。课程用 watch 拆 begin/end，也可像上面在查询时派生，减少多份状态同步。

**补充：**serial 防止较慢旧响应覆盖新查询；不是取消服务器执行。分页事件绑定参照工程化章：current-change 调 load，size-change 调 changeSize，勿再对同一事件加重复 watch。查询失败不应把总数误设为当前页长度。

<a id="s06"></a>

## 6. 员工新增与修改

### 6.1 字段与选项

| 字段 | 类型/来源 |
| --- | --- |
| username、name、phone | 文本；前端校验与后端校验一致 |
| gender | 数字 1 男、2 女 |
| job | 数字；课程 1 班主任、2 讲师、3 学工主管、4 教研主管、5 咨询师，其他按字典 |
| salary | 数字；注意空值与 0 的区别 |
| deptId | 部门接口返回的 id，选项使用数字绑定 `:value` |
| entryDate | `YYYY-MM-DD` |
| image | 上传成功得到的地址 |
| exprList | 工作经历数组，含 begin、end、company、job 等 |

新建时使用工厂创建新对象，避免多次打开共用同一数组：

```javascript
const emptyEmp = () => ({
  username: '', name: '', gender: undefined, phone: '',
  job: undefined, salary: undefined, deptId: undefined,
  entryDate: '', image: '', exprList: []
})
const employee = ref(emptyEmp())
const addExpr = () => employee.value.exprList.push({
  company: '', job: '', exprDate: []
})
const removeExpr = index => employee.value.exprList.splice(index, 1)
```

对经历 `v-for`，实际可编辑列表宜补充稳定的前端临时 key，避免仅以数组下标为 key 导致删中间行时复用错误。动态部门选项通过 queryAllApi 加载，不应写死部门 id。

### 6.2 编辑回显和提交转换

```javascript
const fillForEdit = data => ({
  ...data,
  exprList: (data.exprList || []).map(item => ({
    ...item, exprDate: [item.begin, item.end]
  }))
})
const toPayload = model => ({
  ...model,
  exprList: model.exprList.map(({ exprDate, ...item }) => ({
    ...item,
    begin: Array.isArray(exprDate) ? exprDate[0] : undefined,
    end: Array.isArray(exprDate) ? exprDate[1] : undefined
  }))
})
```

点击编辑：GET `/emps/{id}` → fillForEdit → 打开弹窗 → nextTick 后 clearValidate。保存：表单 validate 通过 → toPayload → id 为 null/undefined 时 POST，否则 PUT → 成功关闭、刷新。日期开始不得晚于结束，应纳入校验；不要用深度 watch 持续改写同一经历对象来互相同步日期，提交时派生更清晰。

编辑接口可能返回额外只读字段，上面用展开保持课程说明；**实际发送应按接口白名单选取字段**，不把 password、createTime 等读取字段原样全部提交。后端也必须拒绝不允许更新的字段。

### 6.3 表单规则

课程要求 username 必填且长 2—20，name 必填且长 2—10，gender 必选，phone 必填并检查格式。规则片段：

```javascript
const rules = {
  username: [
    { required: true, message: '请输入用户名', trigger: 'blur' },
    { min: 2, max: 20, message: '长度为 2—20', trigger: 'blur' }
  ],
  name: [
    { required: true, message: '请输入姓名', trigger: 'blur' },
    { min: 2, max: 10, message: '长度为 2—10', trigger: 'blur' }
  ],
  gender: [{ required: true, message: '请选择性别', trigger: 'change' }],
  phone: [
    { required: true, message: '请输入手机号', trigger: 'blur' },
    { pattern: /^1\d{10}$/, message: '请输入 11 位手机号', trigger: 'blur' }
  ]
}
```

手机号正则只做基本格式判断，不证明号码真实可用。`el-form-item prop` 与字段路径要一致；经历等动态字段需使用对应数组路径配置校验。

### 6.4 头像上传

配套工程使用 el-upload，上传字段名 `file`，地址 `/api/upload`，返回业务 data 为图片地址。el-upload 的默认上传请求**不经过自己的 Axios 实例**，必须显式提供 token。

```vue
<el-upload action="/api/upload" name="file" :show-file-list="false"
  :headers="uploadHeaders" :before-upload="beforeUpload"
  :on-success="uploadSuccess" :on-error="uploadError">
  <img v-if="employee.image" :src="employee.image" alt="员工头像" width="100" />
  <span v-else>上传头像</span>
</el-upload>
```

```javascript
const uploadHeaders = computed(() => ({ token: readLoginUser()?.token || '' }))
const beforeUpload = file => {
  const valid = ['image/jpeg', 'image/png'].includes(file.type) && file.size <= 10 * 1024 * 1024
  if (!valid) ElMessage.error('请选择不超过 10 MB 的 JPG/PNG 图片')
  return valid
}
const uploadSuccess = body => {
  if (body.code === 1) employee.value.image = body.data
  else ElMessage.error(body.msg || '上传失败')
}
const uploadError = () => ElMessage.error('上传失败，请检查网络与登录状态')
```

需要导入 computed、readLoginUser、ElMessage。独立上传的 HTTP 401 还需在自定义上传/错误处理里按应用统一退出逻辑处理；上面是最小提示版。后端必须校验真实文件类型、大小，Nginx 与后端上传限制需一致。参见 [Element Plus Upload](https://element-plus.org/en-US/component/upload.html)。

<a id="s07"></a>

## 7. 员工单删与批量删除

表格增加 `type="selection"` 列，并监听 `@selection-change="selectionChanged"`：

```javascript
const selectedIds = ref([])
const selectionChanged = selection => { selectedIds.value = selection.map(row => row.id) }
const removeEmployees = async ids => {
  if (!ids.length) return ElMessage.warning('请先选择员工')
  try { await ElMessageBox.confirm(`确认删除 ${ids.length} 名员工？`, '提示') }
  catch { return }
  try {
    await deleteEmpApi(ids)
    selectedIds.value = []
    total.value = Math.max(0, total.value - ids.length)
    const lastPage = Math.max(1, Math.ceil(total.value / pageSize.value))
    page.value = Math.min(page.value, lastPage)
    await load()
    ElMessage.success('删除成功')
  } catch (e) { ElMessage.error(e.message || '删除失败') }
}
```

单删传 `[row.id]`，批量传 `selectedIds`。仅在后端确认成功后调整/刷新。上面按本页已删除数量估算最后一页，最终以重新查询返回的 total 为准；多人并发修改时可再处理空页回退。

<a id="s08"></a>

## 8. 登录、路由检查与退出

`src/api/login.js`：

```javascript
import request from '@/utils/request'
export const loginApi = data => request.post('/login', data)
```

登录页在表单校验后执行的核心：

```javascript
try {
  const body = await loginApi({ username: form.value.username, password: form.value.password })
  saveLoginUser(body.data)
  form.value.password = ''
  await router.replace('/dept')
} catch (e) { ElMessage.error(e.message || '登录失败') }
```

业务层 data 内的 id、username、name、token 存为一个 loginUser 对象；显示姓名使用模板插值，避免把服务器文本当 HTML。localStorage 只存字符串，因此读写使用 JSON。

**补充导航体验：**可在路由文件使用 readLoginUser，在全局 beforeEach 中把“无本地 token 且目标不是 login”的导航重定向到 login。它仅控制界面，token 是否有效仍由服务器决定；真正失效由 HTTP 401 统一处理。

退出：确认 → `clearLoginUser()` → `router.replace('/login')`。不要 `localStorage.clear()` 连其他功能的数据也一并清掉。仅删除本地记录不等于服务端撤销 JWT，有效期与撤销机制见 [登录认证](../../../../Backend%20Web%20Fundamentals/笔记/登录认证/登录认证.md)。

<a id="s09"></a>

## 9. 自学练习与完整源码扩展

班级管理可复用“条件分页、回显、新增修改、确认删除”；学员管理还涉及班级筛选、违纪信息等字段，应逐项核对接口文档，不能直接把员工字段改个页面标题。配套完整源码的 API 文件可用来核对请求路径，页面效果不证明后端已实现。

报表页使用 ECharts 获取统计数据后配置图表；图表应在 DOM 挂载后初始化，窗口变化时 resize，组件卸载时 dispose，避免重复实例与监听器泄漏。日志页可复用分页列表。这些属于配套源码扩展，本章不把它们伪称为三份课件已经逐项讲授的核心案例。

<a id="s10"></a>

## 10. 打包与 Nginx 部署

在工程根目录：

```shell
npm run build
```

产物通常在 dist，把 **dist 内部文件** 放到 Nginx 的静态根目录，使 index.html 直接位于 root 下。不能把 src 或 node_modules 当作部署产物；`npm run dev` 也不等于生产部署。

Linux/Nginx server 配置示例（放在被主配置 include 的 conf.d 文件中）：

```nginx
server {
    listen 80;
    server_name localhost;
    root /usr/share/nginx/html;
    index index.html;
    client_max_body_size 10m;
    location / {
        try_files $uri $uri/ /index.html;
    }
    location /api/ {
        proxy_pass http://127.0.0.1:8080/;
    }
}
```

这里 nginx 与后端在同一主机，`/api/emps` 被转发为 `/emps`。proxy_pass 末尾 `/` 的 URI 替换语义与不带 `/` 不同。Docker 中后端地址改为服务名，不能照搬 127.0.0.1，详见 [Docker](../../../../项目部署/笔记/Docker/Docker.md)。

History 路由刷新 `/emp` 时须回退 index.html；否则服务器会找名为 emp 的文件并报 404。参见 [Vue Router History 配置](https://router.vuejs.org/guide/essentials/history-mode)。Windows 课程演示在 nginx 安装目录启动 nginx.exe，默认静态目录为 html；命令提示符可用 `netstat -ano | findstr :80` 检查端口。Linux 路径和 Windows 路径不能混写。

<a id="s11"></a>

## 11. 联调检查与课件对应

按“部门列表→新增→回显修改→删除→员工条件分页→经历与图片→批量删除→登录与过期→打包路由刷新”走完整链路。Network 面板同时看 URL、方法、请求体、token、HTTP 状态与业务 code；不能只看页面是否弹出成功消息。

| 课件 | 页码 | 本文位置 |
| --- | --- | --- |
| 16 | 1—9 | 系统目标、前后端分离 |
| 16 | 10—22 | Layout、路由、嵌套出口 |
| 16 | 23—31 | 部门列表、Axios、代理 |
| 16 | 32—39 | 部门新增、修改、删除 |
| 17 | 1—14 | 员工查询、日期、分页 |
| 17 | 15—23 | 新增员工、经历、校验 |
| 18 | 1—12 | 回显修改、单删与批量删 |
| 18 | 13—20 | 登录、存储、token、退出 |
| 18 | 21—30 | 打包、Nginx、自学练习 |

自测：两个 router-view 各显示什么？Vite proxy 为什么上线后不再生效？为什么 el-upload 需要额外传 token？日期清空后为什么不能直接读取 length？业务 code 0 与 HTTP 401 各在哪里处理？
