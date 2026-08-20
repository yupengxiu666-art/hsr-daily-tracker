#Requires -Version 7
<#
.SYNOPSIS
    一键把崩铁追踪器项目推送到 GitHub，触发 GitHub Actions 自动编译 APK。
.DESCRIPTION
    用法：
        .\push_to_github.ps1 -RepoUrl "https://github.com/你的用户名/hsr-daily-tracker.git"
    如果仓库还不存在，请先去 GitHub 创建一个空的仓库（不要初始化 README）。
#>

param(
    [Parameter(Mandatory)]
    [string]$RepoUrl
)

$ErrorActionPreference = "Stop"
$ProjectDir = Split-Path -Parent $MyInvocation.MyCommand.Definition

# 设置编码
[Console]::OutputEncoding = [System.Text.Encoding]::UTF8
$OutputEncoding = [System.Text.Encoding]::UTF8
chcp 65001 | Out-Null

# 检查 git
if (-not (Get-Command git -ErrorAction SilentlyContinue)) {
    Write-Host "错误：未找到 git，请先安装 Git for Windows。" -ForegroundColor Red
    exit 1
}

Set-Location $ProjectDir

if (-not (Test-Path .git)) {
    Write-Host "正在初始化 Git 仓库..." -ForegroundColor Cyan
    git init
    git branch -M main
} else {
    Write-Host "Git 仓库已存在。" -ForegroundColor Green
}

git add .
git commit -m "update: $(Get-Date -Format 'yyyy-MM-dd HH:mm')" -q 2>$null

try {
    git remote get-url origin | Out-Null
    Write-Host "远程仓库已存在，正在更新 URL..." -ForegroundColor Cyan
    git remote set-url origin $RepoUrl
} catch {
    Write-Host "正在添加远程仓库..." -ForegroundColor Cyan
    git remote add origin $RepoUrl
}

Write-Host "正在推送到 GitHub..." -ForegroundColor Cyan
git push -u origin main

Write-Host "推送完成！请在 GitHub 仓库的 Actions 页面查看构建进度。" -ForegroundColor Green
Write-Host "构建完成后，在 Artifacts 中下载 hsr-tracker-debug-apk。" -ForegroundColor Green
