<template>
  <div class="rich-editor">
    <Toolbar class="toolbar" :editor="editorRef" :default-config="toolbarConfig" mode="simple" />
    <Editor
      v-model="html"
      class="editor"
      :style="{ height }"
      :default-config="editorConfig"
      mode="simple"
      @on-created="(e) => (editorRef = e)"
    />
  </div>
</template>

<script setup>
import '@wangeditor/editor/dist/css/style.css'
import { Editor, Toolbar } from '@wangeditor/editor-for-vue'
import { fileApi } from '@/api'

const props = defineProps({
  modelValue: { type: String, default: '' },
  height: { type: String, default: '320px' },
  placeholder: { type: String, default: '请输入内容…' }
})
const emit = defineEmits(['update:modelValue'])
const editorRef = shallowRef()
const html = computed({
  get: () => props.modelValue || '',
  set: (v) => emit('update:modelValue', v === '<p><br></p>' ? '' : v)
})

const toolbarConfig = {
  excludeKeys: ['group-video', 'fullScreen', 'codeBlock', 'todo', 'insertTable', 'emotion', 'group-indent']
}
const editorConfig = {
  placeholder: props.placeholder,
  MENU_CONF: {
    uploadImage: {
      async customUpload(file, insertFn) {
        const res = await fileApi.upload(file, 'cover')
        insertFn(res.url, res.name, res.url)
      }
    }
  }
}

onBeforeUnmount(() => editorRef.value?.destroy())
</script>

<style scoped lang="scss">
.rich-editor {
  border: 1px solid var(--el-border-color);
  border-radius: 12px;
  overflow: hidden;
  width: 100%;
  .toolbar { border-bottom: 1px solid var(--el-border-color); }
  .editor { overflow-y: hidden; }
}
</style>

<style>
html.dark .rich-editor {
  --w-e-textarea-bg-color: #181c2e;
  --w-e-textarea-color: #e2e8f0;
  --w-e-textarea-border-color: #2c3250;
  --w-e-textarea-slight-border-color: #262b42;
  --w-e-textarea-slight-color: #6b7590;
  --w-e-textarea-slight-bg-color: #1f2438;
  --w-e-textarea-selected-border-color: #5b6cff;
  --w-e-textarea-handler-bg-color: #5b6cff;
  --w-e-toolbar-color: #a5b0c5;
  --w-e-toolbar-bg-color: #1f2438;
  --w-e-toolbar-active-color: #e2e8f0;
  --w-e-toolbar-active-bg-color: #262b42;
  --w-e-toolbar-disabled-color: #4b5470;
  --w-e-toolbar-border-color: #2c3250;
  --w-e-modal-button-bg-color: #262b42;
  --w-e-modal-button-border-color: #2c3250;
}
.w-e-full-screen-container { z-index: 3000 !important; }
</style>
