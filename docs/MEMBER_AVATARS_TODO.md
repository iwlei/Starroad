# 角色内置头像缺失清单（Starroad）

本清单列出星程（Starroad）对齐小星记账角色管理所需的全部 **9 个内置头像**。

## 放置说明

- **存放目录**：`app/src/main/res/drawable/`（或 `drawable-xxhdpi/`）
- **支持格式**：位图（`.png` / `.webp`，推荐 `200×200 px`）或 Android Vector Drawable（`.xml`）；UI 会自动按正圆 `CircleShape` 裁剪。
- **命名规则**：必须与下表「Drawable 资源名」列完全一致（不含扩展名），全部以 `ic_member_` 开头。
- **自动生效机制**：
  - 放入对应资源文件并重新编译后，[`MemberAvatarRegistry`](../app/src/main/java/com/kelsuita/starroad/ui/MasterAvatars.kt) 会自动识别加载，**无需修改任何 Kotlin 代码**；
  - [`keep.xml`](../app/src/main/res/raw/keep.xml) 已声明 `tools:keep="@drawable/ic_acc_*,@drawable/ic_member_*"`，Release 构建开启 R8 资源压缩时不会被误删；
  - 尚未补齐的头像会自动回退为对应的彩色圆形占位徽章；同时完整兼容 `.lch` 备份中的 `m1`~`m9` 编码与相册自定义图片裁剪上传。

---

## 内置角色头像（9 个，按选择器网格顺序）

| # | Drawable 资源名 | 小星 `icon` 编码 | 默认对应角色 | 原版视觉参考 | 状态 |
|---:|---|---|---|---|---|
| 1 | `ic_member_3` | `m3` | 自己（空值默认回退） | 白色玻璃瓶与迷你姜饼屋 | 待补齐 |
| 2 | `ic_member_2` | `m2` | 孩子 | 黄色花朵饼干与条纹吸管 | 待补齐 |
| 3 | `ic_member_8` | `m8` | 父母 | 黄色花壶中的黄色郁金香 | 待补齐 |
| 4 | `ic_member_7` | `m7` | 亲戚 | 蓝底甜甜圈图案 | 待补齐 |
| 5 | `ic_member_1` | `m1` | 朋友 | 俯拍绿松石海面白色游艇 | 待补齐 |
| 6 | `ic_member_6` | `m6` | 家庭公共 | 蓝天下的米色屋顶山墙 | 待补齐 |
| 7 | `ic_member_5` | `m5` | 可选内置头像 | 蓝天棕榈树与木牌 | 待补齐 |
| 8 | `ic_member_4` | `m4` | 可选内置头像 | 微笑的白色小狗 | 待补齐 |
| 9 | `ic_member_9` | `m9` | 可选内置头像 | 仰拍蓝色玻璃摩天大楼 | 待补齐 |
