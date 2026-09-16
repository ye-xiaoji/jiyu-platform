<script setup lang="ts">
import home from '../assets/icons/home.svg'
import packageIcon from '../assets/icons/package.svg'
import robot from '../assets/icons/robot.svg'
import user from '../assets/icons/user.svg'
import arrow from '../assets/icons/arrow-right.svg'
import check from '../assets/icons/check.svg'

withDefaults(defineProps<{ name: 'home' | 'package' | 'robot' | 'user' | 'arrow' | 'check'; size?: number }>(), { size: 20 })
const icons = { home, package: packageIcon, robot, user, arrow, check }
</script>

<template><img class="icon-slot" :src="icons[name]" :width="size" :height="size" alt="" aria-hidden="true" /></template>

<style scoped>.icon-slot { display: inline-block; flex: 0 0 auto; vertical-align: middle; }</style>
