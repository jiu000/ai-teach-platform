import { marked, type MarkedOptions } from 'marked'
import markedKatex from 'marked-katex-extension'
import 'katex/dist/katex.min.css'

// 全局配置 marked
marked.setOptions({
  breaks: true,       // \n 转为 <br>（GFM 风格）
  gfm: true,          // GitHub Flavored Markdown
} as MarkedOptions)

// 配置 marked-katex-extension，支持 $$...$$ 和 $...$ 数学公式
marked.use(
  markedKatex({
    throwOnError: false, // 公式解析出错时不抛异常，显示错误提示
    output: 'html',
    nonStandard: true    // 允许行内公式紧邻非空白字符（如中文括号）
  })
)

/**
 * 已知的 LaTeX 命令名称列表，按长度从长到短排列（用于贪婪匹配）
 */
const LATEX_COMMANDS: string[] = [
  'varepsilon', 'varsigma', 'vartheta', 'underline', 'overline',
  'supseteq', 'subseteq', 'mathfrak', 'upsilon', 'epsilon',
  'partial', 'mathcal', 'mathbb', 'mathrm', 'mathbf', 'mathit',
  'arcsin', 'arccos', 'arctan', 'varphi', 'varrho', 'varpi',
  'approx', 'exists', 'forall', 'supset', 'subset', 'propto',
  'simeq', 'equiv', 'nabla', 'infty', 'notin', 'cdots',
  'ldots', 'vdots', 'ddots', 'times', 'wedge',
  'omega', 'sigma', 'theta', 'kappa', 'lambda', 'delta',
  'alpha', 'gamma', 'Omega', 'Sigma', 'Theta', 'Lambda',
  'Delta', 'Gamma', 'Upsilon',
  'sqrt', 'frac', 'dfrac', 'tfrac', 'text',
  'oint', 'iint', 'iiint', 'prod', 'left', 'right',
  'bigg', 'Bigg', 'tilde', 'ddot',
  'cdot', 'beta', 'zeta', 'iota',
  'sum', 'int', 'vec', 'hat', 'bar', 'dot',
  'div', 'neq', 'leq', 'geq', 'cap', 'cup', 'sim', 'vee',
  'sin', 'cos', 'tan', 'cot', 'sec', 'csc',
  'log', 'lim', 'max', 'min', 'sup', 'inf', 'exp',
  'big', 'Big', 'Phi', 'Psi',
  'eta', 'phi', 'chi', 'psi', 'rho', 'tau',
  'mu', 'nu', 'xi', 'pi', 'Pi', 'Xi',
  'pm', 'mp', 'ln', 'in',
]

/**
 * 在 word 中查找最长的已知 LaTeX 命令前缀
 * 例如: 'omegar' → 'omega', 'DeltaU' → 'Delta', 'lambdaf' → 'lambda'
 */
function findKnownCommand(word: string): string | null {
  for (const cmd of LATEX_COMMANDS) {
    if (word.startsWith(cmd)) {
      return cmd
    }
  }
  return null
}

/**
 * 检查文本中是否存在裸露的 \command（已知 LaTeX 命令）
 * 使用简单的正则字面量，完全避免 new RegExp() 转义问题
 */
function containsBareLatex(text: string): boolean {
  // 匹配 \ 后跟字母序列
  const matches = text.match(/\\([a-zA-Z]+)/g)
  if (!matches) return false
  for (const m of matches) {
    const word = m.slice(1) // 去掉开头的 \
    const cmd = findKnownCommand(word)
    // 只要找到已知命令前缀就算（含精确匹配和粘连情况如 \omegar）
    if (cmd) return true
  }
  return false
}

/**
 * 修复 \commandLetter → \command Letter
 * 例如: \omegar → \omega r, \DeltaU → \Delta U
 */
function fixCommandSpacing(text: string): string {
  return text.replace(/\\([a-zA-Z]+)/g, (_match, word: string) => {
    const cmd = findKnownCommand(word)
    if (!cmd) return _match // 不是已知命令，原样返回
    if (cmd.length === word.length) return _match // 精确匹配，无需修复
    const remainder = word.slice(cmd.length)
    return '\\' + cmd + ' ' + remainder
  })
}

// 中文字符/CJK标点/全角标点 作为切分边界
const CHINESE_BOUNDARY = /([\u4e00-\u9fff\u3000-\u303f\uff01\uff0c\uff1a\uff1b\uff1f\uff08\uff09]+)/
const CHINESE_ONLY = /^[\u4e00-\u9fff\u3000-\u303f\uff01\uff0c\uff1a\uff1b\uff1f\uff08\uff09]+$/

/**
 * 将一个含有裸露 LaTeX 命令的文本片段包裹在 $...$ 中
 * 保留前后空格
 */
function wrapSegment(seg: string): string {
  const trimmed = seg.trim()
  if (!trimmed) return seg
  const leadSpace = seg.match(/^\s*/)?.[0] || ''
  const trailSpace = seg.match(/\s*$/)?.[0] || ''
  return `${leadSpace}$${trimmed}$${trailSpace}`
}

/**
 * 检测并修复 AI 输出中裸露的 LaTeX 命令（未被 $...$ 或 $$...$$ 包裹）
 *
 * 处理逻辑：
 * 1. 保护已有的 $...$、$$...$$、代码块，避免二次处理
 * 2. 修复 \commandLetter → \command Letter（如 \omegar → \omega r）
 * 3. 以中文字符为边界切分文本，将含有裸露 \command 的片段包裹在 $...$ 中
 */
function wrapBareLatex(content: string): string {
  const protectedBlocks: string[] = []
  let processed = content

  // === 保护已有的特殊块 ===
  // 保护代码块 ```...```
  processed = processed.replace(/```[\s\S]*?```/g, (match) => {
    const idx = protectedBlocks.length
    protectedBlocks.push(match)
    return `%%PROT_${idx}%%`
  })
  // 保护行内代码 `...`
  processed = processed.replace(/`[^`\n]+`/g, (match) => {
    const idx = protectedBlocks.length
    protectedBlocks.push(match)
    return `%%PROT_${idx}%%`
  })
  // 保护 $$...$$
  processed = processed.replace(/\$\$([\s\S]*?)\$\$/g, (match) => {
    const idx = protectedBlocks.length
    protectedBlocks.push(match)
    return `%%PROT_${idx}%%`
  })
  // 保护 $...$
  processed = processed.replace(/\$([^\$\n]+?)\$/g, (match) => {
    const idx = protectedBlocks.length
    protectedBlocks.push(match)
    return `%%PROT_${idx}%%`
  })

  // === 修复 \commandLetter → \command Letter ===
  // 多次应用以处理链式命令，如 \sumF\vecr → \sum F\vec r
  for (let i = 0; i < 3; i++) {
    const before = processed
    processed = fixCommandSpacing(processed)
    if (processed === before) break
  }

  // === 逐行处理，避免多行内容被包裹在 $...$ 中（KaTeX 行内公式不支持换行） ===
  const lines = processed.split('\n')
  processed = lines.map(line => {
    // 跳过不含裸露 LaTeX 命令的行
    if (!containsBareLatex(line)) return line

    // 以中文字符/标点为边界切分当前行
    const parts = line.split(CHINESE_BOUNDARY)
    return parts.map(part => {
      if (CHINESE_ONLY.test(part)) return part
      if (!containsBareLatex(part)) return part

      // 如果片段中包含受保护的占位符，需要进一步拆分处理
      if (/%%PROT_\d+%%/.test(part)) {
        const subParts = part.split(/(%%PROT_\d+%%)/)
        return subParts.map(sub => {
          if (/%%PROT_\d+%%/.test(sub)) return sub
          if (!containsBareLatex(sub)) return sub
          return wrapSegment(sub)
        }).join('')
      }

      return wrapSegment(part)
    }).join('')
  }).join('\n')

  // === 还原受保护的块 ===
  processed = processed.replace(/%%PROT_(\d+)%%/g, (_match, idx) => {
    return protectedBlocks[Number(idx)]
  })

  return processed
}

/**
 * 预处理已有 $...$ 和 $$...$$ 公式，确保前后有空格边界
 * 解决中文文本与公式定界符 $ 紧邻时无法正确解析的问题
 */
function preprocessLatex(content: string): string {
  const blockPlaceholders: string[] = []
  let processed = content.replace(/\$\$([\s\S]*?)\$\$/g, (_match, inner) => {
    const idx = blockPlaceholders.length
    blockPlaceholders.push(inner)
    return `%%BLOCK_MATH_${idx}%%`
  })

  processed = processed.replace(/\$([^\$]+?)\$/g, (_match, inner) => {
    return ` $${inner}$ `
  })

  processed = processed.replace(/%%BLOCK_MATH_(\d+)%%/g, (_match, idx) => {
    return `$$${blockPlaceholders[Number(idx)]}$$`
  })

  return processed
}

/**
 * 将 Markdown 文本渲染为 HTML（支持 LaTeX 数学公式）
 *
 * 渲染管道：
 * 1. wrapBareLatex: 检测裸露的 \command 并包裹在 $...$
 * 2. preprocessLatex: 确保 $...$ 边界有空格（兼容中文文本）
 * 3. marked + katex: Markdown → HTML（含公式渲染）
 */
export function renderMarkdown(content: string, options?: MarkedOptions): string {
  const withWrappedLatex = wrapBareLatex(content)
  const preprocessed = preprocessLatex(withWrappedLatex)
  return marked(preprocessed, options) as string
}

export { marked, type MarkedOptions }
