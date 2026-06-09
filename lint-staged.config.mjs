const quotePath = (filePath) => `'${filePath.replaceAll("'", "'\\''")}'`

export default {
  '*.{js,cjs,mjs,ts,vue,json,css,md,yml,yaml}': (files) => {
    const formatTargets = files.filter((file) => !file.endsWith('pnpm-lock.yaml'))

    if (formatTargets.length === 0) {
      return []
    }

    return `prettier --write --ignore-unknown ${formatTargets.map(quotePath).join(' ')}`
  },
  'frontend/src/**/*.{ts,vue}': () => 'pnpm --dir frontend run lint',
}
