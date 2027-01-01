
## 2027-01-01 圆章首页 v1.7/vc8 交付（onoomo/seal-home）
- 金口诀：表单 1:1 易学工具图1（男女/阳阴历分段、起卦时间卡、月将/地分4列宫格、占测、自动保存占位、黑色推演）→ 跳独立结果页 JinkoujueResultActivity（信息卡公历/农历/四值/月将 + 四位大卡干支固定槽位对齐 + 十二宫方盘嵌四柱，宫格=嵌套LinearLayout防丢行）
- 戚都翁：同样跳页结构（表单→QiduwengResultActivity），仍圆章旧风格，待 TA 给易学工具戚都翁截图再对齐
- 引擎来自 wenxin_work 源码 1:1（8 文件纯 Kotlin 改包名），minSdk24 需 desugaring；Kotlin 字符串模板 `$ycn年` CJK 字符并入标识符必须 `${ycn}年`
- 引擎无男女参数（易学工具 sex 传云端接口/表单通用件，不进算法）；易学工具金口诀算法不在 APK（云端 /jinkoujue/index）
- GitHub Actions 今晚排队极慢（10-40 分钟/run），必须盯到终态；Write 工具创建的文件属 root，python 覆写前先 rm
