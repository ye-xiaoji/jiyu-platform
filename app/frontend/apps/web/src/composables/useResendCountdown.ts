import { onUnmounted, ref } from "vue";

export function useResendCountdown(durationSeconds = 60) {
  const remaining = ref(0);
  let timer: ReturnType<typeof setInterval> | undefined;

  function start() {
    if (timer) clearInterval(timer);
    remaining.value = durationSeconds;
    timer = setInterval(() => {
      remaining.value -= 1;
      if (remaining.value <= 0 && timer) {
        clearInterval(timer);
        timer = undefined;
      }
    }, 1000);
  }

  function isCoolingDown() {
    return remaining.value > 0;
  }

  onUnmounted(() => {
    if (timer) clearInterval(timer);
  });

  return { remaining, start, isCoolingDown };
}
