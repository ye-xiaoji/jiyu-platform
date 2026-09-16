<script setup lang="ts">
import home from '../assets/icons/home.svg'
import packageIcon from '../assets/icons/package.svg'
import robot from '../assets/icons/robot.svg'
import user from '../assets/icons/user.svg'
import arrow from '../assets/icons/arrow-right.svg'
import check from '../assets/icons/check.svg'
import cart from '../assets/icons/cart.svg'
import search from '../assets/icons/search.svg'
import filter from '../assets/icons/filter.svg'
import edit from '../assets/icons/edit.svg'
import chart from '../assets/icons/chart.svg'
import comment from '../assets/icons/comment.svg'
import upload from '../assets/icons/upload.svg'
import shield from '../assets/icons/shield.svg'
import heart from '../assets/icons/heart.svg'

withDefaults(defineProps<{ name: 'home' | 'package' | 'robot' | 'user' | 'arrow' | 'check' | 'cart' | 'search' | 'filter' | 'edit' | 'chart' | 'comment' | 'upload' | 'shield' | 'heart'; size?: number }>(), { size: 20 })
const icons = { home, package: packageIcon, robot, user, arrow, check, cart, search, filter, edit, chart, comment, upload, shield, heart }
</script>

<template><img class="icon-slot" :src="icons[name]" :width="size" :height="size" alt="" aria-hidden="true" /></template>

<style scoped>.icon-slot { display: inline-block; flex: 0 0 auto; vertical-align: middle; }</style>
