# 账户图标缺失清单（Starroad）

本清单列出星程（Starroad）对齐小星记账账户图标体系所需的全部 **126 个内置图标**。

## 放置说明

- **存放目录**：`app/src/main/res/drawable/`
- **支持格式**：Android Vector Drawable（`.xml`，推荐 24dp/48dp 视口）或位图（`.png` / `.webp`，推荐 `96×96 px` 或 `128×128 px`，透明背景或圆角底图；UI 会自动按 Miuix G2 squircle 裁剪）
- **命名规则**：必须与下表「Drawable 资源名」列完全一致（不含扩展名），全部以 `ic_acc_` 开头。
- **自动生效机制**：
  - 放入对应资源文件并重新编译后，[AccountIconRegistry](file:///C:/Users/28644/Documents/projects/starroad/app/src/main/java/com/kelsuita/starroad/ui/AccountIcons.kt) 会自动识别加载，**无需修改任何 Kotlin 代码**；
  - [keep.xml](file:///C:/Users/28644/Documents/projects/starroad/app/src/main/res/raw/keep.xml) 已声明 `tools:keep="@drawable/ic_acc_*"`，Release 构建开启 R8 资源压缩时不会被误删；
  - 尚未补齐的图标会自动回退为对应的彩色 G2 圆角文字占位徽章，且完整兼容 `.lch` 备份中的 `icon`（中文预设名）与 `iconRes`（整数编码）。

---

## 一、通用账户图标（17 个）

| # | Drawable 资源名 | 小星预设名 (`icon`) | 兼容 `iconRes` | 状态 |
|---:|---|---|---:|---|
| 1 | `ic_acc_cash` | 现金 | `0` (type=0) | 待补齐 |
| 2 | `ic_acc_debit_card` | 储蓄卡 | type=1 默认 | 待补齐 |
| 3 | `ic_acc_credit_card` | 信用卡 | type=2 默认 | 待补齐 |
| 4 | `ic_acc_prepaid_card` | 储值卡 | type=5 默认 | 待补齐 |
| 5 | `ic_acc_network` | 网络账户 | `1003` / type=3 默认 | 待补齐 |
| 6 | `ic_acc_investment` | 投资账户 | type=4 默认 | 待补齐 |
| 7 | `ic_acc_virtual` | 虚拟账户 | type=6 默认 | 待补齐 |
| 8 | `ic_acc_borrow` | 债务 | `0` (type=7) | 待补齐 |
| 9 | `ic_acc_gjj` | 公积金 | — | 待补齐 |
| 10 | `ic_acc_medicare` | 医保 | — | 待补齐 |
| 11 | `ic_acc_fuel` | 加油 | — | 待补齐 |
| 12 | `ic_acc_charge` | 充电 | — | 待补齐 |
| 13 | `ic_acc_nfc` | NFC | — | 待补齐 |
| 14 | `ic_acc_tunion` | 交通联合 | — | 待补齐 |
| 15 | `ic_acc_petrochina` | 中国石油 | — | 待补齐 |
| 16 | `ic_acc_sinopec` | 中国石化 | — | 待补齐 |
| 17 | `ic_acc_custom` | 自定义 | `28` / 其他类型默认 | 待补齐 |

---

## 二、互联网账户图标（42 个）

| # | Drawable 资源名 | 小星预设名 (`icon`) | 兼容 `iconRes` | 状态 |
|---:|---|---|---:|---|
| 1 | `ic_acc_alipay` | 支付宝 | `1000` | 待补齐 |
| 2 | `ic_acc_yuebao` | 余额宝 | `1015` | 待补齐 |
| 3 | `ic_acc_huabei` | 花呗 | `500` | 待补齐 |
| 4 | `ic_acc_jiebei` | 借呗 | `1011` | 待补齐 |
| 5 | `ic_acc_xiaohebao` | 小荷包（别名：支付宝小荷包） | `1008` | 待补齐 |
| 6 | `ic_acc_yulibao` | 余利宝 | `1012` | 待补齐 |
| 7 | `ic_acc_ant_fortune` | 蚂蚁财富 | `1036` | 待补齐 |
| 8 | `ic_acc_mybank_loan` | 网商贷 | `1023` | 待补齐 |
| 9 | `ic_acc_wechat` | 微信钱包（别名：微信、微信零钱） | `1001` | 待补齐 |
| 10 | `ic_acc_lingqiantong` | 零钱通 | `1016` | 待补齐 |
| 11 | `ic_acc_licaitong` | 理财通 | — | 待补齐 |
| 12 | `ic_acc_weilidai` | 微粒贷 | — | 待补齐 |
| 13 | `ic_acc_fenfu` | 分付 | `1037` | 待补齐 |
| 14 | `ic_acc_xiaoe` | 小鹅花钱 | `1021` | 待补齐 |
| 15 | `ic_acc_unionpay` | 云闪付 | `1004` | 待补齐 |
| 16 | `ic_acc_jd_finance` | 京东金融 | `1033` | 待补齐 |
| 17 | `ic_acc_jd_jinku` | 京东小金库 | `1034` | 待补齐 |
| 18 | `ic_acc_ecny` | 数字人民币 | `1017` | 待补齐 |
| 19 | `ic_acc_bestpay` | 翼支付 | `1013` | 待补齐 |
| 20 | `ic_acc_pdd` | 拼多多（别名：多多钱包） | `1005` | 待补齐 |
| 21 | `ic_acc_qq_wallet` | QQ钱包 | `1002` | 待补齐 |
| 22 | `ic_acc_meituan_pay` | 美团月付（别名：美团） | `501` | 待补齐 |
| 23 | `ic_acc_jd_baitiao` | 京东白条 | `502` | 待补齐 |
| 24 | `ic_acc_eleme` | 饿了么 | `1032` | 待补齐 |
| 25 | `ic_acc_duxiaoman` | 度小满 | `1009` | 待补齐 |
| 26 | `ic_acc_youqianhua` | 百度有钱花 | `1020` | 待补齐 |
| 27 | `ic_acc_dou_fenqi` | Dou分期（别名：抖音月付） | `503` | 待补齐 |
| 28 | `ic_acc_360_jietiao` | 360借条 | `1014` | 待补齐 |
| 29 | `ic_acc_wacai` | 挖财 | `1030` | 待补齐 |
| 30 | `ic_acc_eastmoney` | 东方财富 | `1035` | 待补齐 |
| 31 | `ic_acc_douyin` | 抖音 | `1006` | 待补齐 |
| 32 | `ic_acc_kuaishou` | 快手 | `1007` | 待补齐 |
| 33 | `ic_acc_bilibili` | 哔哩哔哩 | `1018` | 待补齐 |
| 34 | `ic_acc_weibo` | 微博 | `1019` | 待补齐 |
| 35 | `ic_acc_vipshop` | 唯品会 | `1022` | 待补齐 |
| 36 | `ic_acc_yonghui` | 永辉 | `1024` | 待补齐 |
| 37 | `ic_acc_suning` | 苏宁 | `1025` | 待补齐 |
| 38 | `ic_acc_xiaomi` | 小米 | `1029` | 待补齐 |
| 39 | `ic_acc_huawei` | 华为 | `1031` | 待补齐 |
| 40 | `ic_acc_cmcc` | 中国移动 | `1026` | 待补齐 |
| 41 | `ic_acc_cucc` | 中国联通 | `1027` | 待补齐 |
| 42 | `ic_acc_ctcc` | 中国电信 | `1028` | 待补齐 |

---

## 三、银行与卡组织图标（67 个）

| # | Drawable 资源名 | 小星预设名 (`icon`) | 兼容 `iconRes` | 状态 |
|---:|---|---|---:|---|
| 1 | `ic_acc_bank_baoshang` | 包商银行 | — | 待补齐 |
| 2 | `ic_acc_bank_bob` | 北京银行 | `1` | 待补齐 |
| 3 | `ic_acc_bank_aibank` | 百信银行 | `121` | 待补齐 |
| 4 | `ic_acc_bank_cqcb` | 重庆银行 | `125` | 待补齐 |
| 5 | `ic_acc_bank_cscb` | 长沙银行 | `2` | 待补齐 |
| 6 | `ic_acc_bank_bocd` | 成都银行 | `3` | 待补齐 |
| 7 | `ic_acc_bank_dazhou` | 达州银行 | `128` | 待补齐 |
| 8 | `ic_acc_bank_icbc` | 工商银行 | `4` | 待补齐 |
| 9 | `ic_acc_bank_gsbank` | 甘肃银行 | `104` | 待补齐 |
| 10 | `ic_acc_bank_ceb` | 光大银行 | `5` | 待补齐 |
| 11 | `ic_acc_bank_cgb` | 广发银行 | `6` | 待补齐 |
| 12 | `ic_acc_bank_gzcb` | 广州银行 | `7` | 待补齐 |
| 13 | `ic_acc_bank_bgz` | 贵州银行 | `116` | 待补齐 |
| 14 | `ic_acc_bank_ganzhou` | 赣州银行 | `123` | 待补齐 |
| 15 | `ic_acc_bank_hebei` | 河北银行 | `122` | 待补齐 |
| 16 | `ic_acc_bank_hubei` | 湖北银行 | `127` | 待补齐 |
| 17 | `ic_acc_bank_hrbb` | 哈尔滨银行 | `105` | 待补齐 |
| 18 | `ic_acc_bank_hsbc` | 汇丰银行 | `126` | 待补齐 |
| 19 | `ic_acc_bank_hrxj` | 华融湘江银行 | `112` | 待补齐 |
| 20 | `ic_acc_bank_hzbank` | 杭州银行 | `8` | 待补齐 |
| 21 | `ic_acc_bank_egbank` | 恒丰银行 | `9` | 待补齐 |
| 22 | `ic_acc_bank_citi` | 花旗银行 | `106` | 待补齐 |
| 23 | `ic_acc_bank_hsbank` | 徽商银行 | `11` | 待补齐 |
| 24 | `ic_acc_bank_hxb` | 华夏银行 | `10` | 待补齐 |
| 25 | `ic_acc_bank_ccb` | 建设银行 | `12` | 待补齐 |
| 26 | `ic_acc_bank_jsb` | 江苏银行 | `13` | 待补齐 |
| 27 | `ic_acc_bank_jjbank` | 九江银行 | `119` | 待补齐 |
| 28 | `ic_acc_bank_bocom` | 交通银行 | `14` | 待补齐 |
| 29 | `ic_acc_bank_jxbank` | 江西银行 | `129` | 待补齐 |
| 30 | `ic_acc_bank_klb` | 昆仑银行 | `133` | 待补齐 |
| 31 | `ic_acc_bank_lzbank` | 兰州银行 | `107` | 待补齐 |
| 32 | `ic_acc_bank_liuzhou` | 柳州银行 | `114` | 待补齐 |
| 33 | `ic_acc_bank_cmbc` | 民生银行 | `15` | 待补齐 |
| 34 | `ic_acc_bank_rcc` | 农村信用社 | `102` | 待补齐 |
| 35 | `ic_acc_bank_njcb` | 南京银行 | `16` | 待补齐 |
| 36 | `ic_acc_bank_nbcb` | 宁波银行 | `17` | 待补齐 |
| 37 | `ic_acc_bank_abc` | 农业银行 | `18` | 待补齐 |
| 38 | `ic_acc_bank_pab` | 平安银行 | `19` | 待补齐 |
| 39 | `ic_acc_bank_spdb` | 浦发银行 | `20` | 待补齐 |
| 40 | `ic_acc_bank_qdccb` | 青岛银行 | `108` | 待补齐 |
| 41 | `ic_acc_bank_qhb` | 青海银行 | `109` | 待补齐 |
| 42 | `ic_acc_bank_qlb` | 齐鲁银行 | `120` | 待补齐 |
| 43 | `ic_acc_bank_bos` | 上海银行 | `21` | 待补齐 |
| 44 | `ic_acc_bank_shengjing` | 盛京银行 | `115` | 待补齐 |
| 45 | `ic_acc_bank_shanxi` | 山西银行 | `113` | 待补齐 |
| 46 | `ic_acc_bank_suzhou` | 苏州银行 | `130` | 待补齐 |
| 47 | `ic_acc_bank_tzbank` | 台州银行 | `117` | 待补齐 |
| 48 | `ic_acc_bank_uccb` | 乌鲁木齐银行 | `131` | 待补齐 |
| 49 | `ic_acc_bank_mybank` | 网商银行 | `1010` | 待补齐 |
| 50 | `ic_acc_bank_webank` | 微众银行 | `103` | 待补齐 |
| 51 | `ic_acc_bank_wzcb` | 温州银行 | `118` | 待补齐 |
| 52 | `ic_acc_bank_xab` | 西安银行 | `101` | 待补齐 |
| 53 | `ic_acc_bank_xmccb` | 厦门银行 | `110` | 待补齐 |
| 54 | `ic_acc_bank_cib` | 兴业银行 | `22` | 待补齐 |
| 55 | `ic_acc_bank_psbc` | 邮政储蓄 | `23` | 待补齐 |
| 56 | `ic_acc_bank_zbank` | 众邦银行 | `124` | 待补齐 |
| 57 | `ic_acc_bank_crbank` | 珠海华润银行 | `132` | 待补齐 |
| 58 | `ic_acc_bank_cmb` | 招商银行 | `24` | 待补齐 |
| 59 | `ic_acc_bank_czbank` | 浙商银行 | `25` | 待补齐 |
| 60 | `ic_acc_bank_boc` | 中国银行 | `26` | 待补齐 |
| 61 | `ic_acc_bank_citic` | 中信银行 | `27` | 待补齐 |
| 62 | `ic_acc_bank_zybank` | 中原银行 | `100` | 待补齐 |
| 63 | `ic_acc_bank_zzbank` | 郑州银行 | `111` | 待补齐 |
| 64 | `ic_acc_card_mastercard` | 万事达卡 | — | 待补齐 |
| 65 | `ic_acc_card_amex` | 美国运通 | — | 待补齐 |
| 66 | `ic_acc_card_visa` | VISA | — | 待补齐 |
| 67 | `ic_acc_card_jcb` | JCB | — | 待补齐 |
