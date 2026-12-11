<script setup>
  import { ref,onMounted} from 'vue'
  const count = ref(0)

  function plus(){
    count.value++
  }

  onMounted(() => {
    console.log("资源挂载完成")
  })
</script>

<template>
  <button v-on:click="plus">{{ count }}</button>
</template>

<style scoped></style>