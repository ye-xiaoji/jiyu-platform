# DDD 转 MVC R0 基线与迁移映射 v1

> 状态：R0 盘点已完成，等待 Claude 审核。本文档只记录事实、映射、证据与留白，不进行业务包移动，不包含提交或推送结论。

## 1. 范围与停止点

- 执行范围：指南 R0 的基线归属、迁移映射、跨模块依赖、HTTP 契约、测试盘点、工具链与测试环境核验。
- 明确未执行：R1 及后续批次、任何 Java/XML/测试包移动、业务逻辑修改、数据库迁移、主库操作、`scripts/reset-jiyu-test.sql`、commit、push。
- 生成本文档及同步两份规则文档属于 R0 授权的文档动作；其余现有工作区改动均保留。

## 2. 基线归属与保护

### 2.1 Git 基线

- 分支：`refactor/ddd-to-mvc`。
- HEAD：`7d6f64c1b60cdc063a5b7a9169790995c03cd644`。
- 指南声明起点为 `dev` 的 `7d6f64c`；当前 HEAD 与该声明一致。
- R0 开始前工作区：15 个已跟踪修改、80 个未跟踪文件（含 `tmp/` 下临时资产）。本轮不替所有者决定归档或提交。
- 所有者决定：**待确认**。在所有者确认归属和归档方式前，不开始文件移动；本文档不等于 Git 基线提交。

### 2.2 R0 开始前已跟踪修改（保留）

| 文件 | 归属建议 |
|---|---|
| `app/backend/src/main/java/com/jiyu/cart/application/CartService.java` | 既有未提交工作，保留在重构起点；由所有者决定是否纳入基线 |
| `app/backend/src/main/java/com/jiyu/cart/infrastructure/persistence/CartItemMapper.java` | 既有未提交工作，保留在重构起点；由所有者决定是否纳入基线 |
| `app/backend/src/main/java/com/jiyu/common/error/ErrorCode.java` | 既有未提交工作，保留在重构起点；由所有者决定是否纳入基线 |
| `app/backend/src/main/java/com/jiyu/common/security/JwtTokenProvider.java` | 既有未提交工作，保留在重构起点；由所有者决定是否纳入基线 |
| `app/backend/src/main/java/com/jiyu/order/application/OrderService.java` | 既有未提交工作，保留在重构起点；由所有者决定是否纳入基线 |
| `app/backend/src/main/java/com/jiyu/product/domain/ProductConstants.java` | 既有未提交工作，保留在重构起点；由所有者决定是否纳入基线 |
| `app/backend/src/main/java/com/jiyu/product/infrastructure/persistence/ProductMapper.java` | 既有未提交工作，保留在重构起点；由所有者决定是否纳入基线 |
| `app/backend/src/main/java/com/jiyu/product/web/AdminProductDtos.java` | 既有未提交工作，保留在重构起点；由所有者决定是否纳入基线 |
| `app/backend/src/main/resources/application-dev.yml` | 既有未提交工作，保留在重构起点；由所有者决定是否纳入基线 |
| `app/backend/src/test/java/com/jiyu/cart/CartIntegrationTest.java` | 既有未提交工作，保留在重构起点；由所有者决定是否纳入基线 |
| `app/backend/src/test/java/com/jiyu/common/security/JwtTokenProviderTest.java` | 既有未提交工作，保留在重构起点；由所有者决定是否纳入基线 |
| `app/backend/src/test/java/com/jiyu/order/OrderIntegrationTest.java` | 既有未提交工作，保留在重构起点；由所有者决定是否纳入基线 |
| `app/backend/src/test/java/com/jiyu/product/AdminProductIntegrationTest.java` | 既有未提交工作，保留在重构起点；由所有者决定是否纳入基线 |
| `app/frontend/apps/web/src/views/me/MeView.vue` | 既有未提交工作，保留在重构起点；由所有者决定是否纳入基线 |
| `docs/README.md` | 既有未提交工作，保留在重构起点；由所有者决定是否纳入基线 |

### 2.3 敏感配置与未跟踪资产

- `app/backend/src/main/resources/http-client.env.json` 未跟踪；仅做键名级扫描，未把内容写入本文档。扫描未发现 `password/secret/token/private-key/api-key/authorization/bearer/dsn/cookie` 等敏感键模式；SHA-256：`BBAC0F4E667A5B5AA45904001585CA951BC8A778402A9F35CFEBA5DCF308A8D8`。是否纳入 Git：待所有者确认，当前不纳入。
- 未跟踪的并发测试、设计文档、知识库资产和 `tmp/` 临时目录不自动纳入重构；它们只在下方哈希快照中登记。
- 以下哈希快照是在本文档写入前采集，用于保护当前工作区；不包含本文档自身。
- 已建立仓库外只读保护副本：`C:\Users\a123\AppData\Local\Temp\jiyu-r0-baseline-20261031-1058`，覆盖当前 97 个已修改/未跟踪文件，共 19,570,680 bytes（R2-1 至 R2-4 第二次返修同步时点）；本文档更新后同步刷新了副本中的本文档。副本不等于 Git 提交，所有者仍需确认正式基线归档方式。

| 状态 | 路径 | SHA-256 |
|---|---|---|
| ` M` | `app/backend/src/main/java/com/jiyu/cart/application/CartService.java` | `D03B7F9CF5E62467EE2AFA4402D05E57AB0967B761AA8DD42EB02C56EE4E9B82` |
| ` M` | `app/backend/src/main/java/com/jiyu/cart/infrastructure/persistence/CartItemMapper.java` | `871695AE84E2E6B89F9B1A192BC0142329C73B2B304B892158E753F1FBCE4B99` |
| ` M` | `app/backend/src/main/java/com/jiyu/common/error/ErrorCode.java` | `A1A05E9924E7266F66FA7C01782261004A473FB96562371947895BA744F5504B` |
| ` M` | `app/backend/src/main/java/com/jiyu/common/security/JwtTokenProvider.java` | `DAF66682063385ED1407F34DE4730F2D537593F2DC95A5D92474D99E150B3975` |
| ` M` | `app/backend/src/main/java/com/jiyu/order/application/OrderService.java` | `79E7B969E43AD705603E4792B732261E8282641AE31C550A0E038ACDA53B2437` |
| ` M` | `app/backend/src/main/java/com/jiyu/product/domain/ProductConstants.java` | `E061D37FFE7A78A3E6DF1B7CD495D84C031B80022101F86426BFF69D4A505901` |
| ` M` | `app/backend/src/main/java/com/jiyu/product/infrastructure/persistence/ProductMapper.java` | `83E7C699D67CC1C2AAF936094794E26CEE05BC67DCEE19566CC9B9B85B1D7724` |
| ` M` | `app/backend/src/main/java/com/jiyu/product/web/AdminProductDtos.java` | `5A962FF063F1FB23092E16C0B541C2BDD55948269A335DEAE624790661A9F095` |
| ` M` | `app/backend/src/main/resources/application-dev.yml` | `EBCF644B46049F1B57BC03E9D16CDFB9F10C4193A179767622DF582453D54CAA` |
| ` M` | `app/backend/src/test/java/com/jiyu/cart/CartIntegrationTest.java` | `4EDF99C14371A1918F53DD034E0DF3A5249E6D1504CD90694C8C60F623286092` |
| ` M` | `app/backend/src/test/java/com/jiyu/common/security/JwtTokenProviderTest.java` | `CB3DAF0C1F2455A0C8CB5BF4A42D00C6E16CCD8581947469EE6D3191ED3E1A14` |
| ` M` | `app/backend/src/test/java/com/jiyu/order/OrderIntegrationTest.java` | `3759306B940603CA0779375A30581EC1EDD503539B5CB5075B28EE2A5CB92B16` |
| ` M` | `app/backend/src/test/java/com/jiyu/product/AdminProductIntegrationTest.java` | `BDA11363D35FE2877B20A073F182D2F794D0343A2E25308A8AF367711AE75319` |
| ` M` | `app/frontend/apps/web/src/views/me/MeView.vue` | `ECA8A29486CC66CF60D0CECBA8643DEE3CA17093C9D8041E652E6DA65A8C0D99` |
| ` M` | `docs/README.md` | `5A1A84E21AD65BB031CF6A1D53996EEF864E082C1F060ABCF3521187FDC6DBE7` |
| ` M` | `docs/rules/代码质量规范-v1.md` | `EDBDFB4C4373A07D8EEABCDD4B6E53E6B9C3F85B6AD54D12013D217E61B15CF3` |
| ` M` | `docs/rules/开发协作规则-v1.md` | `01B888B0952BF5DCA5D2E88A43242561F9F95485668188BABF0D0B6EF69FC480` |
| `??` | `app/backend/src/main/resources/http-client.env.json` | `BBAC0F4E667A5B5AA45904001585CA951BC8A778402A9F35CFEBA5DCF308A8D8` |
| `??` | `app/backend/src/test/java/com/jiyu/cart/CartConcurrencyIntegrationTest.java` | `CD0697CE195BE0BD1C66175DAFA0FB85888EC18F045FAB6A7DD356206F1EF515` |
| `??` | `docs/design/08-DDD领域驱动设计入门.md` | `6E02FA633F45DEAEA507D33EBD3811230956FB5BDAED43C342B6A7CBADCA3DEA` |
| `??` | `docs/design/机域与知光项目逐模块实现对比及优化建议.pdf` | `6E7C18FBFE24D1CC9534C0ED97C5CDB711B12808826E8EB56FA3190D470371DF` |
| `??` | `docs/design/知光与机域-按模块实现比对-v1.html` | `E27129648D03A258D4C7820B871BE8B901B66AF43F199714CCF2AEE43618DA9B` |
| `??` | `docs/design/知光与机域-按模块实现比对-v1.pdf` | `61BEF699F006131021309F2B20CE3BBD2F67F2E3D138E433B6556C01CF68931B` |
| `??` | `docs/kb/auth-layers.mmd` | `ED2699050631FB600C58FE8BEBAFB6C92A36C67C17D296AA2DF8DA66616AA91C` |
| `??` | `docs/kb/walkthrough/auth-module-walkthrough.html` | `2CAA0CDE28901D53119DA6D6B69E947354568192E19E6194152A9B53358DBBE9` |
| `??` | `docs/plan/DDD转MVC重构行动指南-v1.md` | `42729C2008ACC932141FF7100A10BA599201448914819AE5131B6462E58D6B7E` |
| `??` | `docs/plan/前端视觉精修与交互缺陷探查轮-v1.md` | `2F3B4492F5D828828F6F687D831FF3D2F99C340EDF6369CAE1E9A93C1EAD9188` |
| `??` | `docs/plan/前端页面美化轮-v1.md` | `4D0E81C58705201A90DFD8226E70DE4845806286749ACB1EE75C6CFC0F47BFBD` |
| `??` | `tmp/pdfs/bookmarked.pdf` | `6E7C18FBFE24D1CC9534C0ED97C5CDB711B12808826E8EB56FA3190D470371DF` |
| `??` | `tmp/pdfs/build_comparison.py` | `00E27394F8D97D3675051C590D1AC26DE34FBE37156664A57717247E3E785BDC` |
| `??` | `tmp/pdfs/pdf-text.txt` | `0F7D6CA20A8731AA000CEE8FE08D11C20CFE807E6279D8FF8DDE0FEDC19FEAB4` |
| `??` | `tmp/pdfs/rendered/contact-1.png` | `568EF1CEBFF102BD4F132FB1CD5096A8B74669A4AD1E6C9BD8A03B2CE62234CA` |
| `??` | `tmp/pdfs/rendered/contact-2.png` | `FC466ADC0ABEFFC4B3A477CDD78CD104CBA9DBD83A43A37AA2F9EFD1A539722E` |
| `??` | `tmp/pdfs/rendered/contact-3.png` | `05C246D25985AB6FE26567E2A768A7B4414B8FE0DA7BD09D7A4CC648FF9E9202` |
| `??` | `tmp/pdfs/rendered/contact-4.png` | `26353FB750E1A5CADA27FB80475CFCE80B99123637911B7424DD11C4828D1BF2` |
| `??` | `tmp/pdfs/rendered/page-01.png` | `A365F3ED9271433F0FC90A97D1161504363E1BD76D12ECA8ED33C97A456452B5` |
| `??` | `tmp/pdfs/rendered/page-02.png` | `5CF496ACD751D664654192A164A0EF32583621CAEF440DBA9F66BE736CA4F89B` |
| `??` | `tmp/pdfs/rendered/page-03.png` | `80BD3E69CFE6982D3EE2B5A2D72048A10193C1B492C7EA7970FA6E392A70B45F` |
| `??` | `tmp/pdfs/rendered/page-04.png` | `AACAFE13392CC161FA7A162A9941EA1BFB14838FD288BC6528158170CC51CE74` |
| `??` | `tmp/pdfs/rendered/page-05.png` | `59D46C2789935FF2E53DCC71696E4810214CA1DA701F728E423ECA059446C809` |
| `??` | `tmp/pdfs/rendered/page-06.png` | `C2505591C165D1F47A8D647ECDFB9C6F3454F461B08ABBA153B3D68399AD3697` |
| `??` | `tmp/pdfs/rendered/page-07.png` | `E67388A28CF3F8E7FBAF505EBA545AC701160541FE69B6DE7D1BF674E20290BA` |
| `??` | `tmp/pdfs/rendered/page-08.png` | `62DD1491A1A5AC01A16814F66BEA3B3A92D175E5AE64B70063306B0E79F62EE8` |
| `??` | `tmp/pdfs/rendered/page-09.png` | `23F9E27D4C41583CB50054AA402A29BB51AF3B76371EADC501469283ACCC7BBF` |
| `??` | `tmp/pdfs/rendered/page-10.png` | `559870B7988DAFFE87D115D90A2FCFC95BE1895CA8AE2E3AE24CA9474A91E6F3` |
| `??` | `tmp/pdfs/rendered/page-11.png` | `AFFD4E00242ED44FDC951DF981F8676F425769205297DCE50DC8E6502807A2C9` |
| `??` | `tmp/pdfs/rendered/page-12.png` | `09D57BD75C09720054F66E4F05651B40ED35C6FBD33F8A90B7E8A14052CAC2CB` |
| `??` | `tmp/pdfs/rendered/page-13.png` | `15579E809C5E39612F48FE2E612B4350DDE8473F5CC6E1DD47CCB15C2A29092F` |
| `??` | `tmp/pdfs/rendered/page-14.png` | `E76F27B8B7C2227CD5D5B95EB1853DEABE6FF37A7C5E213FD53A72BE676B6517` |
| `??` | `tmp/pdfs/rendered/page-15.png` | `72C312E1721775C75E6A63C5B02AE53A5D76604F2FB8524C31A8FFEA77EFB455` |
| `??` | `tmp/pdfs/rendered/page-16.png` | `14F9EA79E321BA6D5C75350730F1DD53992FDDDB396F05ED0727FAADC74471E9` |
| `??` | `tmp/pdfs/rendered/page-17.png` | `8DC48ADD3D971DD7E0A6EB3C8BC129978B58A010534ABC29B1180E8EF32BB12B` |
| `??` | `tmp/pdfs/rendered/page-18.png` | `46A3283A97F19C947D818C7F4100CF77078C574319F2ADAB06F5FF07C6B36C51` |
| `??` | `tmp/pdfs/rendered/page-19.png` | `F331B7AC4D226ABF53D32EE54622E10C8D3230F3D2BF31544514CA7C0BD2321A` |
| `??` | `tmp/pdfs/rendered/page-20.png` | `881791CA49F0E2F73D81C8779F2018D1061CBD6F85423B930FF67B9350220D31` |
| `??` | `tmp/pdfs/rendered/page-21.png` | `8AD2F49364EE117B81278D5D0B34356E5AFD8672B272D7F0CBDC44BF6972E084` |
| `??` | `tmp/pdfs/rendered/page-22.png` | `E584576EA4643EBF99DBD3DEC6985D9B2F45E6C4C063BAED5B740F7AFB3AA33B` |
| `??` | `tmp/pdfs/rendered/page-23.png` | `A862957A70DFBF4C5F1F6871FC027755C76CDD8A093515F4212FBBFD32EAFC63` |
| `??` | `tmp/pdfs/rendered/page-24.png` | `5D9F66F2B695C4A63ED858697E4728AE17EFECE59B90F5C012CDB8A3D391943E` |
| `??` | `tmp/pdfs/rendered/page-25.png` | `0E401217597A369017614C143336A0EBC9108CD5DBD8F86BFEDF451C36F77DE7` |
| `??` | `tmp/pdfs/rendered/page-26.png` | `786422AF2B49C9A29018725A7BC0C80F85FC0D55EEE5839E5388AEC5BE13CCF3` |
| `??` | `tmp/pdfs/rendered/page-27.png` | `689F1BC13E5CABB303C7FFD10B2FBFD82AA55770834F75DE0FD5CF099BAF998E` |
| `??` | `tmp/pdfs/rendered/page-28.png` | `63AA76B459487012065B56B919DB561E93B037258AFB7AB2006D692055715B06` |
| `??` | `tmp/pdfs/rendered_final/contact-1.png` | `A7493A03067C6AA1DA970928372D817AE876C3CC68822FC279CCBE634E12CD24` |
| `??` | `tmp/pdfs/rendered_final/contact-2.png` | `202DCCE1D2291D83E5BC321A79F624894FE0AD7CB04BBF42887953B9F2FC347F` |
| `??` | `tmp/pdfs/rendered_final/contact-3.png` | `02E4E730AFDEC24F844B94E475727AAA80BA866DD677E89C46D7122BFC15527B` |
| `??` | `tmp/pdfs/rendered_final/contact-4.png` | `26353FB750E1A5CADA27FB80475CFCE80B99123637911B7424DD11C4828D1BF2` |
| `??` | `tmp/pdfs/rendered_final/page-01.png` | `A365F3ED9271433F0FC90A97D1161504363E1BD76D12ECA8ED33C97A456452B5` |
| `??` | `tmp/pdfs/rendered_final/page-02.png` | `5CF496ACD751D664654192A164A0EF32583621CAEF440DBA9F66BE736CA4F89B` |
| `??` | `tmp/pdfs/rendered_final/page-03.png` | `80BD3E69CFE6982D3EE2B5A2D72048A10193C1B492C7EA7970FA6E392A70B45F` |
| `??` | `tmp/pdfs/rendered_final/page-04.png` | `AACAFE13392CC161FA7A162A9941EA1BFB14838FD288BC6528158170CC51CE74` |
| `??` | `tmp/pdfs/rendered_final/page-05.png` | `59D46C2789935FF2E53DCC71696E4810214CA1DA701F728E423ECA059446C809` |
| `??` | `tmp/pdfs/rendered_final/page-06.png` | `26619BCC3AA790A7290F93AE50418ACB84F9E8B77FE5B47216ACC56CBD13FFEB` |
| `??` | `tmp/pdfs/rendered_final/page-07.png` | `A5FD7725D566D87BBAC67EDAFD516B4FD68A4BE05C14A7A1EA90C1887E35CB48` |
| `??` | `tmp/pdfs/rendered_final/page-08.png` | `0EBFD993D23FB9DACFF1A13CE1F7DBB976D7F8BB6B859FDCB62B1F7924EC5DA9` |
| `??` | `tmp/pdfs/rendered_final/page-09.png` | `19BFD683C85DB3454FBC0333B46D865FE17304FD123E62BBCE5AB87DBB761CDC` |
| `??` | `tmp/pdfs/rendered_final/page-10.png` | `1F175B70B13E4BCD1FB9099574A5C61AA318263A3D4BD027B6A68484273D515B` |
| `??` | `tmp/pdfs/rendered_final/page-11.png` | `74B5649403C616771E88FCDA179049EA80A306921A3FAB679E5B3A7EF5BAF613` |
| `??` | `tmp/pdfs/rendered_final/page-12.png` | `ACCCEB5DE94BA867BEB74D42486019FB439CDDC3961E257C06F733C3BEAC7978` |
| `??` | `tmp/pdfs/rendered_final/page-13.png` | `53F349860592455D07CBF7A47C12E575C15DBA830FF6343A5E52F432CD8515E3` |
| `??` | `tmp/pdfs/rendered_final/page-14.png` | `260E6AD7D70A2A37097046A0BBF1FDC68CC4583764FD942716FABBAB1DDC42F0` |
| `??` | `tmp/pdfs/rendered_final/page-15.png` | `3E0584F4FB82034AE7D9CC29C6E94C624EA4C81025FBBF7D4867A00C311F0715` |
| `??` | `tmp/pdfs/rendered_final/page-16.png` | `0B5E6A6AFA9D90ACE52C158129E61A3810D0A7C757D782EB2111F4748E7ADA23` |
| `??` | `tmp/pdfs/rendered_final/page-17.png` | `27356E18B752BEC1541F0D9BE53F6E1079640052C2B2530AC7A2F51BA46E3CA4` |
| `??` | `tmp/pdfs/rendered_final/page-18.png` | `71908C81D75728E171CFCCF54902043E264D34927FAAC365029A6B991CBA8A87` |
| `??` | `tmp/pdfs/rendered_final/page-19.png` | `F331B7AC4D226ABF53D32EE54622E10C8D3230F3D2BF31544514CA7C0BD2321A` |
| `??` | `tmp/pdfs/rendered_final/page-20.png` | `A969A4076745559F6F2F15D572F18A25FC44353EBAB1F0C1659BBAF47CB13548` |
| `??` | `tmp/pdfs/rendered_final/page-21.png` | `BFDC39F7B8D8A240380698BE049FBC85218B649D6C08D70EBFE375A89E197B38` |
| `??` | `tmp/pdfs/rendered_final/page-22.png` | `FE17ED1899EFCE5D9B34B2CB70C980FF10AE290DEEECD6B135C024FADF28B48A` |
| `??` | `tmp/pdfs/rendered_final/page-23.png` | `A862957A70DFBF4C5F1F6871FC027755C76CDD8A093515F4212FBBFD32EAFC63` |
| `??` | `tmp/pdfs/rendered_final/page-24.png` | `9D05B87609A1853AEFAE194D32F854380B1AAA54A59C654F087F39B32B35E981` |
| `??` | `tmp/pdfs/rendered_final/page-25.png` | `0E401217597A369017614C143336A0EBC9108CD5DBD8F86BFEDF451C36F77DE7` |
| `??` | `tmp/pdfs/rendered_final/page-26.png` | `786422AF2B49C9A29018725A7BC0C80F85FC0D55EEE5839E5388AEC5BE13CCF3` |
| `??` | `tmp/pdfs/rendered_final/page-27.png` | `689F1BC13E5CABB303C7FFD10B2FBFD82AA55770834F75DE0FD5CF099BAF998E` |
| `??` | `tmp/pdfs/rendered_final/page-28.png` | `63AA76B459487012065B56B919DB561E93B037258AFB7AB2006D692055715B06` |
| `??` | `tmp/pdfs/source-index.json` | `1B4D48C95265C826B18F5B8307910DFA005EAF96BBD2F507EDB28A3A83CE9008` |

## 3. 规模、目标映射与覆盖

- 主代码：185 个 Java 文件；测试：23 个 `*Test.java` 文件；Mapper XML：10 个；Flyway SQL：25 个，最高版本 V25。
- 端点：91 个 Spring MVC mapping；其中普通 JSON、SSE、媒体三类契约均保留盘点。
- 映射覆盖断言：下表逐项列出主代码 185/185 个文件；`package-info.java` 与启动类保持原 FQCN。

### 3.1 逐文件旧 FQCN → 新 FQCN

| 源文件 | 旧 FQCN | 目标 FQCN | 职责归类 |
|---|---|---|---|
| `app/backend/src/main/java/com/jiyu/admin/application/AdminOverviewService.java` | `com.jiyu.admin.application.AdminOverviewService` | `com.jiyu.admin.service.AdminOverviewService` | service/business helper |
| `app/backend/src/main/java/com/jiyu/admin/application/AdminUserService.java` | `com.jiyu.admin.application.AdminUserService` | `com.jiyu.admin.service.AdminUserService` | service/business helper |
| `app/backend/src/main/java/com/jiyu/admin/infrastructure/persistence/AdminOverviewMapper.java` | `com.jiyu.admin.infrastructure.persistence.AdminOverviewMapper` | `com.jiyu.admin.mapper.AdminOverviewMapper` | Mapper |
| `app/backend/src/main/java/com/jiyu/admin/infrastructure/persistence/AdminOverviewRow.java` | `com.jiyu.admin.infrastructure.persistence.AdminOverviewRow` | `com.jiyu.admin.projection.AdminOverviewRow` | query projection |
| `app/backend/src/main/java/com/jiyu/admin/infrastructure/persistence/AdminUserPageRow.java` | `com.jiyu.admin.infrastructure.persistence.AdminUserPageRow` | `com.jiyu.admin.projection.AdminUserPageRow` | query projection |
| `app/backend/src/main/java/com/jiyu/admin/package-info.java` | `com.jiyu.admin.package-info` | `com.jiyu.admin.package-info` | root/package-info |
| `app/backend/src/main/java/com/jiyu/admin/web/AdminOverviewController.java` | `com.jiyu.admin.web.AdminOverviewController` | `com.jiyu.admin.controller.AdminOverviewController` | HTTP controller |
| `app/backend/src/main/java/com/jiyu/admin/web/AdminOverviewDtos.java` | `com.jiyu.admin.web.AdminOverviewDtos` | `com.jiyu.admin.dto.AdminOverviewDtos` | HTTP DTO/query |
| `app/backend/src/main/java/com/jiyu/admin/web/AdminUserController.java` | `com.jiyu.admin.web.AdminUserController` | `com.jiyu.admin.controller.AdminUserController` | HTTP controller |
| `app/backend/src/main/java/com/jiyu/admin/web/AdminUserDtos.java` | `com.jiyu.admin.web.AdminUserDtos` | `com.jiyu.admin.dto.AdminUserDtos` | HTTP DTO/query |
| `app/backend/src/main/java/com/jiyu/ai/application/AdminAiService.java` | `com.jiyu.ai.application.AdminAiService` | `com.jiyu.ai.service.AdminAiService` | service/business helper |
| `app/backend/src/main/java/com/jiyu/ai/application/AiProperties.java` | `com.jiyu.ai.application.AiProperties` | `com.jiyu.ai.config.AiProperties` | configuration/initializer |
| `app/backend/src/main/java/com/jiyu/ai/application/AiService.java` | `com.jiyu.ai.application.AiService` | `com.jiyu.ai.service.AiService` | service/business helper |
| `app/backend/src/main/java/com/jiyu/ai/domain/AiCallStatus.java` | `com.jiyu.ai.domain.AiCallStatus` | `com.jiyu.ai.enums.AiCallStatus` | business enum/constant |
| `app/backend/src/main/java/com/jiyu/ai/domain/AiMessageRole.java` | `com.jiyu.ai.domain.AiMessageRole` | `com.jiyu.ai.enums.AiMessageRole` | business enum/constant |
| `app/backend/src/main/java/com/jiyu/ai/infrastructure/AiConfiguration.java` | `com.jiyu.ai.infrastructure.AiConfiguration` | `com.jiyu.ai.config.AiConfiguration` | configuration |
| `app/backend/src/main/java/com/jiyu/ai/infrastructure/persistence/AiCallLogDO.java` | `com.jiyu.ai.infrastructure.persistence.AiCallLogDO` | `com.jiyu.ai.entity.AiCallLogDO` | persistent entity |
| `app/backend/src/main/java/com/jiyu/ai/infrastructure/persistence/AiCallLogMapper.java` | `com.jiyu.ai.infrastructure.persistence.AiCallLogMapper` | `com.jiyu.ai.mapper.AiCallLogMapper` | Mapper |
| `app/backend/src/main/java/com/jiyu/ai/infrastructure/persistence/AiErrorCountRow.java` | `com.jiyu.ai.infrastructure.persistence.AiErrorCountRow` | `com.jiyu.ai.projection.AiErrorCountRow` | query projection |
| `app/backend/src/main/java/com/jiyu/ai/infrastructure/persistence/AiKnowledgeMapper.java` | `com.jiyu.ai.infrastructure.persistence.AiKnowledgeMapper` | `com.jiyu.ai.mapper.AiKnowledgeMapper` | Mapper |
| `app/backend/src/main/java/com/jiyu/ai/infrastructure/persistence/AiMessageDO.java` | `com.jiyu.ai.infrastructure.persistence.AiMessageDO` | `com.jiyu.ai.entity.AiMessageDO` | persistent entity |
| `app/backend/src/main/java/com/jiyu/ai/infrastructure/persistence/AiMessageMapper.java` | `com.jiyu.ai.infrastructure.persistence.AiMessageMapper` | `com.jiyu.ai.mapper.AiMessageMapper` | Mapper |
| `app/backend/src/main/java/com/jiyu/ai/infrastructure/persistence/AiSessionDO.java` | `com.jiyu.ai.infrastructure.persistence.AiSessionDO` | `com.jiyu.ai.entity.AiSessionDO` | persistent entity |
| `app/backend/src/main/java/com/jiyu/ai/infrastructure/persistence/AiSessionMapper.java` | `com.jiyu.ai.infrastructure.persistence.AiSessionMapper` | `com.jiyu.ai.mapper.AiSessionMapper` | Mapper |
| `app/backend/src/main/java/com/jiyu/ai/infrastructure/persistence/AiStatsRow.java` | `com.jiyu.ai.infrastructure.persistence.AiStatsRow` | `com.jiyu.ai.projection.AiStatsRow` | query projection |
| `app/backend/src/main/java/com/jiyu/ai/infrastructure/persistence/AiTrendRow.java` | `com.jiyu.ai.infrastructure.persistence.AiTrendRow` | `com.jiyu.ai.projection.AiTrendRow` | query projection |
| `app/backend/src/main/java/com/jiyu/ai/infrastructure/persistence/ArticleSearchRow.java` | `com.jiyu.ai.infrastructure.persistence.ArticleSearchRow` | `com.jiyu.ai.projection.ArticleSearchRow` | query projection |
| `app/backend/src/main/java/com/jiyu/ai/infrastructure/persistence/ProductSearchRow.java` | `com.jiyu.ai.infrastructure.persistence.ProductSearchRow` | `com.jiyu.ai.projection.ProductSearchRow` | query projection |
| `app/backend/src/main/java/com/jiyu/ai/infrastructure/redis/AiQuotaStore.java` | `com.jiyu.ai.infrastructure.redis.AiQuotaStore` | `com.jiyu.ai.store.AiQuotaStore` | store interface/adapter |
| `app/backend/src/main/java/com/jiyu/ai/infrastructure/redis/AiRedisKeys.java` | `com.jiyu.ai.infrastructure.redis.AiRedisKeys` | `com.jiyu.ai.store.AiRedisKeys` | store interface/adapter |
| `app/backend/src/main/java/com/jiyu/ai/infrastructure/redis/InMemoryAiQuotaStore.java` | `com.jiyu.ai.infrastructure.redis.InMemoryAiQuotaStore` | `com.jiyu.ai.store.InMemoryAiQuotaStore` | store interface/adapter |
| `app/backend/src/main/java/com/jiyu/ai/infrastructure/redis/RedisAiQuotaStore.java` | `com.jiyu.ai.infrastructure.redis.RedisAiQuotaStore` | `com.jiyu.ai.store.RedisAiQuotaStore` | store interface/adapter |
| `app/backend/src/main/java/com/jiyu/ai/package-info.java` | `com.jiyu.ai.package-info` | `com.jiyu.ai.package-info` | root/package-info |
| `app/backend/src/main/java/com/jiyu/ai/web/AdminAiController.java` | `com.jiyu.ai.web.AdminAiController` | `com.jiyu.ai.controller.AdminAiController` | HTTP controller |
| `app/backend/src/main/java/com/jiyu/ai/web/AdminAiDtos.java` | `com.jiyu.ai.web.AdminAiDtos` | `com.jiyu.ai.dto.AdminAiDtos` | HTTP DTO/query |
| `app/backend/src/main/java/com/jiyu/ai/web/AiController.java` | `com.jiyu.ai.web.AiController` | `com.jiyu.ai.controller.AiController` | HTTP controller |
| `app/backend/src/main/java/com/jiyu/ai/web/AiDtos.java` | `com.jiyu.ai.web.AiDtos` | `com.jiyu.ai.dto.AiDtos` | HTTP DTO/query |
| `app/backend/src/main/java/com/jiyu/auth/application/AdminAccountInitializer.java` | `com.jiyu.auth.application.AdminAccountInitializer` | `com.jiyu.auth.config.AdminAccountInitializer` | configuration/initializer |
| `app/backend/src/main/java/com/jiyu/auth/application/AdminProperties.java` | `com.jiyu.auth.application.AdminProperties` | `com.jiyu.auth.config.AdminProperties` | configuration/initializer |
| `app/backend/src/main/java/com/jiyu/auth/application/AuthAuditService.java` | `com.jiyu.auth.application.AuthAuditService` | `com.jiyu.auth.service.AuthAuditService` | service/business helper |
| `app/backend/src/main/java/com/jiyu/auth/application/AuthPropertiesConfiguration.java` | `com.jiyu.auth.application.AuthPropertiesConfiguration` | `com.jiyu.auth.config.AuthPropertiesConfiguration` | configuration/initializer |
| `app/backend/src/main/java/com/jiyu/auth/application/AuthRateLimitStore.java` | `com.jiyu.auth.application.AuthRateLimitStore` | `com.jiyu.auth.store.AuthRateLimitStore` | store interface |
| `app/backend/src/main/java/com/jiyu/auth/application/AuthSecurityProperties.java` | `com.jiyu.auth.application.AuthSecurityProperties` | `com.jiyu.auth.config.AuthSecurityProperties` | configuration/initializer |
| `app/backend/src/main/java/com/jiyu/auth/application/AuthService.java` | `com.jiyu.auth.application.AuthService` | `com.jiyu.auth.service.AuthService` | service/business helper |
| `app/backend/src/main/java/com/jiyu/auth/application/ConsoleEmailSender.java` | `com.jiyu.auth.application.ConsoleEmailSender` | `com.jiyu.auth.mail.ConsoleEmailSender` | mail adapter |
| `app/backend/src/main/java/com/jiyu/auth/application/EmailSender.java` | `com.jiyu.auth.application.EmailSender` | `com.jiyu.auth.mail.EmailSender` | mail adapter |
| `app/backend/src/main/java/com/jiyu/auth/application/RefreshTokenStore.java` | `com.jiyu.auth.application.RefreshTokenStore` | `com.jiyu.auth.store.RefreshTokenStore` | store interface |
| `app/backend/src/main/java/com/jiyu/auth/application/VerificationCodeCheck.java` | `com.jiyu.auth.application.VerificationCodeCheck` | `com.jiyu.auth.service.VerificationCodeCheck` | service/business helper |
| `app/backend/src/main/java/com/jiyu/auth/application/VerificationCodeService.java` | `com.jiyu.auth.application.VerificationCodeService` | `com.jiyu.auth.service.VerificationCodeService` | service/business helper |
| `app/backend/src/main/java/com/jiyu/auth/application/VerificationCodeStore.java` | `com.jiyu.auth.application.VerificationCodeStore` | `com.jiyu.auth.store.VerificationCodeStore` | store interface |
| `app/backend/src/main/java/com/jiyu/auth/domain/CodePurpose.java` | `com.jiyu.auth.domain.CodePurpose` | `com.jiyu.auth.enums.CodePurpose` | business enum/constant |
| `app/backend/src/main/java/com/jiyu/auth/infrastructure/storage/AuthRedisKeys.java` | `com.jiyu.auth.infrastructure.storage.AuthRedisKeys` | `com.jiyu.auth.store.AuthRedisKeys` | store interface/adapter |
| `app/backend/src/main/java/com/jiyu/auth/infrastructure/storage/InMemoryAuthRateLimitStore.java` | `com.jiyu.auth.infrastructure.storage.InMemoryAuthRateLimitStore` | `com.jiyu.auth.store.InMemoryAuthRateLimitStore` | store interface/adapter |
| `app/backend/src/main/java/com/jiyu/auth/infrastructure/storage/InMemoryRefreshTokenStore.java` | `com.jiyu.auth.infrastructure.storage.InMemoryRefreshTokenStore` | `com.jiyu.auth.store.InMemoryRefreshTokenStore` | store interface/adapter |
| `app/backend/src/main/java/com/jiyu/auth/infrastructure/storage/InMemoryVerificationCodeStore.java` | `com.jiyu.auth.infrastructure.storage.InMemoryVerificationCodeStore` | `com.jiyu.auth.store.InMemoryVerificationCodeStore` | store interface/adapter |
| `app/backend/src/main/java/com/jiyu/auth/infrastructure/storage/RedisAuthRateLimitStore.java` | `com.jiyu.auth.infrastructure.storage.RedisAuthRateLimitStore` | `com.jiyu.auth.store.RedisAuthRateLimitStore` | store interface/adapter |
| `app/backend/src/main/java/com/jiyu/auth/infrastructure/storage/RedisRefreshTokenStore.java` | `com.jiyu.auth.infrastructure.storage.RedisRefreshTokenStore` | `com.jiyu.auth.store.RedisRefreshTokenStore` | store interface/adapter |
| `app/backend/src/main/java/com/jiyu/auth/infrastructure/storage/RedisVerificationCodeStore.java` | `com.jiyu.auth.infrastructure.storage.RedisVerificationCodeStore` | `com.jiyu.auth.store.RedisVerificationCodeStore` | store interface/adapter |
| `app/backend/src/main/java/com/jiyu/auth/package-info.java` | `com.jiyu.auth.package-info` | `com.jiyu.auth.package-info` | root/package-info |
| `app/backend/src/main/java/com/jiyu/auth/web/AuthController.java` | `com.jiyu.auth.web.AuthController` | `com.jiyu.auth.controller.AuthController` | HTTP controller |
| `app/backend/src/main/java/com/jiyu/auth/web/AuthDtos.java` | `com.jiyu.auth.web.AuthDtos` | `com.jiyu.auth.dto.AuthDtos` | HTTP DTO/query |
| `app/backend/src/main/java/com/jiyu/cart/application/CartService.java` | `com.jiyu.cart.application.CartService` | `com.jiyu.cart.service.CartService` | service/business helper |
| `app/backend/src/main/java/com/jiyu/cart/domain/CartItemState.java` | `com.jiyu.cart.domain.CartItemState` | `com.jiyu.cart.enums.CartItemState` | business enum/constant |
| `app/backend/src/main/java/com/jiyu/cart/infrastructure/persistence/CartItemDO.java` | `com.jiyu.cart.infrastructure.persistence.CartItemDO` | `com.jiyu.cart.entity.CartItemDO` | persistent entity |
| `app/backend/src/main/java/com/jiyu/cart/infrastructure/persistence/CartItemMapper.java` | `com.jiyu.cart.infrastructure.persistence.CartItemMapper` | `com.jiyu.cart.mapper.CartItemMapper` | Mapper |
| `app/backend/src/main/java/com/jiyu/cart/infrastructure/persistence/CartItemRow.java` | `com.jiyu.cart.infrastructure.persistence.CartItemRow` | `com.jiyu.cart.projection.CartItemRow` | query projection |
| `app/backend/src/main/java/com/jiyu/cart/package-info.java` | `com.jiyu.cart.package-info` | `com.jiyu.cart.package-info` | root/package-info |
| `app/backend/src/main/java/com/jiyu/cart/web/CartController.java` | `com.jiyu.cart.web.CartController` | `com.jiyu.cart.controller.CartController` | HTTP controller |
| `app/backend/src/main/java/com/jiyu/cart/web/CartDtos.java` | `com.jiyu.cart.web.CartDtos` | `com.jiyu.cart.dto.CartDtos` | HTTP DTO/query |
| `app/backend/src/main/java/com/jiyu/common/config/AuditMetaObjectHandler.java` | `com.jiyu.common.config.AuditMetaObjectHandler` | `com.jiyu.common.config.AuditMetaObjectHandler` | 公共持久化配置，保留 |
| `app/backend/src/main/java/com/jiyu/common/config/MybatisPlusConfig.java` | `com.jiyu.common.config.MybatisPlusConfig` | `com.jiyu.common.config.MybatisPlusConfig` | 公共持久化配置，保留 |
| `app/backend/src/main/java/com/jiyu/common/error/BizException.java` | `com.jiyu.common.error.BizException` | `com.jiyu.common.error.BizException` | 公共错误模型，保留 |
| `app/backend/src/main/java/com/jiyu/common/error/ErrorCode.java` | `com.jiyu.common.error.ErrorCode` | `com.jiyu.common.error.ErrorCode` | 公共错误码，保留 |
| `app/backend/src/main/java/com/jiyu/common/error/RequestValidationException.java` | `com.jiyu.common.error.RequestValidationException` | `com.jiyu.common.error.RequestValidationException` | 公共校验错误，保留 |
| `app/backend/src/main/java/com/jiyu/common/infrastructure/redis/RedisStringStore.java` | `com.jiyu.common.infrastructure.redis.RedisStringStore` | `com.jiyu.common.redis.RedisStringStore` | common facade |
| `app/backend/src/main/java/com/jiyu/common/package-info.java` | `com.jiyu.common.package-info` | `com.jiyu.common.package-info` | root/package-info |
| `app/backend/src/main/java/com/jiyu/common/persistence/BaseDO.java` | `com.jiyu.common.persistence.BaseDO` | `com.jiyu.common.persistence.BaseDO` | 公共持久化基类，保留 |
| `app/backend/src/main/java/com/jiyu/common/security/JwtAuthenticationFilter.java` | `com.jiyu.common.security.JwtAuthenticationFilter` | `com.jiyu.common.security.JwtAuthenticationFilter` | 公共安全基础设施，保留 |
| `app/backend/src/main/java/com/jiyu/common/security/JwtProperties.java` | `com.jiyu.common.security.JwtProperties` | `com.jiyu.common.security.JwtProperties` | 公共安全配置，保留 |
| `app/backend/src/main/java/com/jiyu/common/security/JwtTokenProvider.java` | `com.jiyu.common.security.JwtTokenProvider` | `com.jiyu.common.security.JwtTokenProvider` | 公共安全令牌服务，保留 |
| `app/backend/src/main/java/com/jiyu/common/security/RestAccessDeniedHandler.java` | `com.jiyu.common.security.RestAccessDeniedHandler` | `com.jiyu.common.security.RestAccessDeniedHandler` | 公共安全处理器，保留 |
| `app/backend/src/main/java/com/jiyu/common/security/RestAuthenticationEntryPoint.java` | `com.jiyu.common.security.RestAuthenticationEntryPoint` | `com.jiyu.common.security.RestAuthenticationEntryPoint` | 公共安全处理器，保留 |
| `app/backend/src/main/java/com/jiyu/common/security/SecurityConfig.java` | `com.jiyu.common.security.SecurityConfig` | `com.jiyu.common.security.SecurityConfig` | 公共安全配置，保留 |
| `app/backend/src/main/java/com/jiyu/common/web/ApiResponse.java` | `com.jiyu.common.web.ApiResponse` | `com.jiyu.common.web.ApiResponse` | 公共 HTTP 能力，保留 |
| `app/backend/src/main/java/com/jiyu/common/web/GlobalExceptionHandler.java` | `com.jiyu.common.web.GlobalExceptionHandler` | `com.jiyu.common.web.GlobalExceptionHandler` | 公共 HTTP 能力，保留 |
| `app/backend/src/main/java/com/jiyu/common/web/HealthController.java` | `com.jiyu.common.web.HealthController` | `com.jiyu.common.web.HealthController` | 公共 HTTP 能力，保留 |
| `app/backend/src/main/java/com/jiyu/common/web/HealthResponse.java` | `com.jiyu.common.web.HealthResponse` | `com.jiyu.common.web.HealthResponse` | 公共 HTTP 能力，保留 |
| `app/backend/src/main/java/com/jiyu/common/web/PageQuery.java` | `com.jiyu.common.web.PageQuery` | `com.jiyu.common.web.PageQuery` | 公共 HTTP 能力，保留 |
| `app/backend/src/main/java/com/jiyu/common/web/PageResult.java` | `com.jiyu.common.web.PageResult` | `com.jiyu.common.web.PageResult` | 公共 HTTP 能力，保留 |
| `app/backend/src/main/java/com/jiyu/community/application/AdminContentService.java` | `com.jiyu.community.application.AdminContentService` | `com.jiyu.community.service.AdminContentService` | service/business helper |
| `app/backend/src/main/java/com/jiyu/community/application/CommunityService.java` | `com.jiyu.community.application.CommunityService` | `com.jiyu.community.service.CommunityService` | service/business helper |
| `app/backend/src/main/java/com/jiyu/community/domain/ArticleCategory.java` | `com.jiyu.community.domain.ArticleCategory` | `com.jiyu.community.enums.ArticleCategory` | business enum/constant |
| `app/backend/src/main/java/com/jiyu/community/domain/CommentTargetType.java` | `com.jiyu.community.domain.CommentTargetType` | `com.jiyu.community.enums.CommentTargetType` | business enum/constant |
| `app/backend/src/main/java/com/jiyu/community/domain/ContentVisibilityStatus.java` | `com.jiyu.community.domain.ContentVisibilityStatus` | `com.jiyu.community.enums.ContentVisibilityStatus` | business enum/constant |
| `app/backend/src/main/java/com/jiyu/community/domain/HelpStatus.java` | `com.jiyu.community.domain.HelpStatus` | `com.jiyu.community.enums.HelpStatus` | business enum/constant |
| `app/backend/src/main/java/com/jiyu/community/domain/PostType.java` | `com.jiyu.community.domain.PostType` | `com.jiyu.community.enums.PostType` | business enum/constant |
| `app/backend/src/main/java/com/jiyu/community/infrastructure/persistence/ArticleDO.java` | `com.jiyu.community.infrastructure.persistence.ArticleDO` | `com.jiyu.community.entity.ArticleDO` | persistent entity |
| `app/backend/src/main/java/com/jiyu/community/infrastructure/persistence/ArticleMapper.java` | `com.jiyu.community.infrastructure.persistence.ArticleMapper` | `com.jiyu.community.mapper.ArticleMapper` | Mapper |
| `app/backend/src/main/java/com/jiyu/community/infrastructure/persistence/CommentDO.java` | `com.jiyu.community.infrastructure.persistence.CommentDO` | `com.jiyu.community.entity.CommentDO` | persistent entity |
| `app/backend/src/main/java/com/jiyu/community/infrastructure/persistence/CommentMapper.java` | `com.jiyu.community.infrastructure.persistence.CommentMapper` | `com.jiyu.community.mapper.CommentMapper` | Mapper |
| `app/backend/src/main/java/com/jiyu/community/infrastructure/persistence/PostDO.java` | `com.jiyu.community.infrastructure.persistence.PostDO` | `com.jiyu.community.entity.PostDO` | persistent entity |
| `app/backend/src/main/java/com/jiyu/community/infrastructure/persistence/PostMapper.java` | `com.jiyu.community.infrastructure.persistence.PostMapper` | `com.jiyu.community.mapper.PostMapper` | Mapper |
| `app/backend/src/main/java/com/jiyu/community/package-info.java` | `com.jiyu.community.package-info` | `com.jiyu.community.package-info` | root/package-info |
| `app/backend/src/main/java/com/jiyu/community/web/AdminContentController.java` | `com.jiyu.community.web.AdminContentController` | `com.jiyu.community.controller.AdminContentController` | HTTP controller |
| `app/backend/src/main/java/com/jiyu/community/web/AdminContentDtos.java` | `com.jiyu.community.web.AdminContentDtos` | `com.jiyu.community.dto.AdminContentDtos` | HTTP DTO/query |
| `app/backend/src/main/java/com/jiyu/community/web/CommunityController.java` | `com.jiyu.community.web.CommunityController` | `com.jiyu.community.controller.CommunityController` | HTTP controller |
| `app/backend/src/main/java/com/jiyu/community/web/CommunityDtos.java` | `com.jiyu.community.web.CommunityDtos` | `com.jiyu.community.dto.CommunityDtos` | HTTP DTO/query |
| `app/backend/src/main/java/com/jiyu/intent/application/PurchaseIntentService.java` | `com.jiyu.intent.application.PurchaseIntentService` | `com.jiyu.intent.service.PurchaseIntentService` | service/business helper |
| `app/backend/src/main/java/com/jiyu/intent/domain/PurchaseIntentStatus.java` | `com.jiyu.intent.domain.PurchaseIntentStatus` | `com.jiyu.intent.enums.PurchaseIntentStatus` | business enum/constant |
| `app/backend/src/main/java/com/jiyu/intent/domain/PurchaseIntentType.java` | `com.jiyu.intent.domain.PurchaseIntentType` | `com.jiyu.intent.enums.PurchaseIntentType` | business enum/constant |
| `app/backend/src/main/java/com/jiyu/intent/infrastructure/persistence/PurchaseIntentDO.java` | `com.jiyu.intent.infrastructure.persistence.PurchaseIntentDO` | `com.jiyu.intent.entity.PurchaseIntentDO` | persistent entity |
| `app/backend/src/main/java/com/jiyu/intent/infrastructure/persistence/PurchaseIntentMapper.java` | `com.jiyu.intent.infrastructure.persistence.PurchaseIntentMapper` | `com.jiyu.intent.mapper.PurchaseIntentMapper` | Mapper |
| `app/backend/src/main/java/com/jiyu/intent/infrastructure/persistence/PurchaseIntentPageRow.java` | `com.jiyu.intent.infrastructure.persistence.PurchaseIntentPageRow` | `com.jiyu.intent.projection.PurchaseIntentPageRow` | query projection |
| `app/backend/src/main/java/com/jiyu/intent/package-info.java` | `com.jiyu.intent.package-info` | `com.jiyu.intent.package-info` | root/package-info |
| `app/backend/src/main/java/com/jiyu/intent/web/AdminPurchaseIntentController.java` | `com.jiyu.intent.web.AdminPurchaseIntentController` | `com.jiyu.intent.controller.AdminPurchaseIntentController` | HTTP controller |
| `app/backend/src/main/java/com/jiyu/intent/web/PurchaseIntentController.java` | `com.jiyu.intent.web.PurchaseIntentController` | `com.jiyu.intent.controller.PurchaseIntentController` | HTTP controller |
| `app/backend/src/main/java/com/jiyu/intent/web/PurchaseIntentDtos.java` | `com.jiyu.intent.web.PurchaseIntentDtos` | `com.jiyu.intent.dto.PurchaseIntentDtos` | HTTP DTO/query |
| `app/backend/src/main/java/com/jiyu/interaction/application/InteractionService.java` | `com.jiyu.interaction.application.InteractionService` | `com.jiyu.interaction.service.InteractionService` | service/business helper |
| `app/backend/src/main/java/com/jiyu/interaction/application/MeService.java` | `com.jiyu.interaction.application.MeService` | `com.jiyu.interaction.service.MeService` | service/business helper |
| `app/backend/src/main/java/com/jiyu/interaction/domain/FavoriteTargetType.java` | `com.jiyu.interaction.domain.FavoriteTargetType` | `com.jiyu.interaction.enums.FavoriteTargetType` | business enum/constant |
| `app/backend/src/main/java/com/jiyu/interaction/domain/LikeTargetType.java` | `com.jiyu.interaction.domain.LikeTargetType` | `com.jiyu.interaction.enums.LikeTargetType` | business enum/constant |
| `app/backend/src/main/java/com/jiyu/interaction/infrastructure/persistence/ContentLikeDO.java` | `com.jiyu.interaction.infrastructure.persistence.ContentLikeDO` | `com.jiyu.interaction.entity.ContentLikeDO` | persistent entity |
| `app/backend/src/main/java/com/jiyu/interaction/infrastructure/persistence/ContentLikeMapper.java` | `com.jiyu.interaction.infrastructure.persistence.ContentLikeMapper` | `com.jiyu.interaction.mapper.ContentLikeMapper` | Mapper |
| `app/backend/src/main/java/com/jiyu/interaction/infrastructure/persistence/FavoriteDO.java` | `com.jiyu.interaction.infrastructure.persistence.FavoriteDO` | `com.jiyu.interaction.entity.FavoriteDO` | persistent entity |
| `app/backend/src/main/java/com/jiyu/interaction/infrastructure/persistence/FavoriteMapper.java` | `com.jiyu.interaction.infrastructure.persistence.FavoriteMapper` | `com.jiyu.interaction.mapper.FavoriteMapper` | Mapper |
| `app/backend/src/main/java/com/jiyu/interaction/infrastructure/persistence/MeCommentPageRow.java` | `com.jiyu.interaction.infrastructure.persistence.MeCommentPageRow` | `com.jiyu.interaction.projection.MeCommentPageRow` | query projection |
| `app/backend/src/main/java/com/jiyu/interaction/web/InteractionController.java` | `com.jiyu.interaction.web.InteractionController` | `com.jiyu.interaction.controller.InteractionController` | HTTP controller |
| `app/backend/src/main/java/com/jiyu/interaction/web/InteractionDtos.java` | `com.jiyu.interaction.web.InteractionDtos` | `com.jiyu.interaction.dto.InteractionDtos` | HTTP DTO/query |
| `app/backend/src/main/java/com/jiyu/interaction/web/MeController.java` | `com.jiyu.interaction.web.MeController` | `com.jiyu.interaction.controller.MeController` | HTTP controller |
| `app/backend/src/main/java/com/jiyu/interaction/web/MeDtos.java` | `com.jiyu.interaction.web.MeDtos` | `com.jiyu.interaction.dto.MeDtos` | HTTP DTO/query |
| `app/backend/src/main/java/com/jiyu/JiyuApplication.java` | `com.jiyu.JiyuApplication` | `com.jiyu.JiyuApplication` | root/package-info |
| `app/backend/src/main/java/com/jiyu/media/application/MediaService.java` | `com.jiyu.media.application.MediaService` | `com.jiyu.media.service.MediaService` | service/business helper |
| `app/backend/src/main/java/com/jiyu/media/domain/MediaType.java` | `com.jiyu.media.domain.MediaType` | `com.jiyu.media.enums.MediaType` | business enum/constant |
| `app/backend/src/main/java/com/jiyu/media/infrastructure/MediaConfiguration.java` | `com.jiyu.media.infrastructure.MediaConfiguration` | `com.jiyu.media.config.MediaConfiguration` | configuration |
| `app/backend/src/main/java/com/jiyu/media/infrastructure/MediaProperties.java` | `com.jiyu.media.infrastructure.MediaProperties` | `com.jiyu.media.config.MediaProperties` | configuration |
| `app/backend/src/main/java/com/jiyu/media/infrastructure/persistence/MediaFileDO.java` | `com.jiyu.media.infrastructure.persistence.MediaFileDO` | `com.jiyu.media.entity.MediaFileDO` | persistent entity |
| `app/backend/src/main/java/com/jiyu/media/infrastructure/persistence/MediaFileMapper.java` | `com.jiyu.media.infrastructure.persistence.MediaFileMapper` | `com.jiyu.media.mapper.MediaFileMapper` | Mapper |
| `app/backend/src/main/java/com/jiyu/media/infrastructure/persistence/MediaOwnerRow.java` | `com.jiyu.media.infrastructure.persistence.MediaOwnerRow` | `com.jiyu.media.projection.MediaOwnerRow` | query projection |
| `app/backend/src/main/java/com/jiyu/media/infrastructure/persistence/MediaReferenceRow.java` | `com.jiyu.media.infrastructure.persistence.MediaReferenceRow` | `com.jiyu.media.projection.MediaReferenceRow` | query projection |
| `app/backend/src/main/java/com/jiyu/media/infrastructure/storage/LocalMediaStorage.java` | `com.jiyu.media.infrastructure.storage.LocalMediaStorage` | `com.jiyu.media.storage.LocalMediaStorage` | media storage |
| `app/backend/src/main/java/com/jiyu/media/infrastructure/storage/MediaStorage.java` | `com.jiyu.media.infrastructure.storage.MediaStorage` | `com.jiyu.media.storage.MediaStorage` | media storage |
| `app/backend/src/main/java/com/jiyu/media/web/AdminMediaController.java` | `com.jiyu.media.web.AdminMediaController` | `com.jiyu.media.controller.AdminMediaController` | HTTP controller |
| `app/backend/src/main/java/com/jiyu/media/web/MediaController.java` | `com.jiyu.media.web.MediaController` | `com.jiyu.media.controller.MediaController` | HTTP controller |
| `app/backend/src/main/java/com/jiyu/media/web/MediaDtos.java` | `com.jiyu.media.web.MediaDtos` | `com.jiyu.media.dto.MediaDtos` | HTTP DTO/query |
| `app/backend/src/main/java/com/jiyu/order/application/OrderNoGenerator.java` | `com.jiyu.order.application.OrderNoGenerator` | `com.jiyu.order.service.OrderNoGenerator` | service/business helper |
| `app/backend/src/main/java/com/jiyu/order/application/OrderService.java` | `com.jiyu.order.application.OrderService` | `com.jiyu.order.service.OrderService` | service/business helper |
| `app/backend/src/main/java/com/jiyu/order/domain/MockPaymentResult.java` | `com.jiyu.order.domain.MockPaymentResult` | `com.jiyu.order.enums.MockPaymentResult` | business enum/constant |
| `app/backend/src/main/java/com/jiyu/order/domain/OrderSource.java` | `com.jiyu.order.domain.OrderSource` | `com.jiyu.order.enums.OrderSource` | business enum/constant |
| `app/backend/src/main/java/com/jiyu/order/domain/OrderStatus.java` | `com.jiyu.order.domain.OrderStatus` | `com.jiyu.order.enums.OrderStatus` | business enum/constant |
| `app/backend/src/main/java/com/jiyu/order/infrastructure/persistence/OrderDO.java` | `com.jiyu.order.infrastructure.persistence.OrderDO` | `com.jiyu.order.entity.OrderDO` | persistent entity |
| `app/backend/src/main/java/com/jiyu/order/infrastructure/persistence/OrderItemDO.java` | `com.jiyu.order.infrastructure.persistence.OrderItemDO` | `com.jiyu.order.entity.OrderItemDO` | persistent entity |
| `app/backend/src/main/java/com/jiyu/order/infrastructure/persistence/OrderItemMapper.java` | `com.jiyu.order.infrastructure.persistence.OrderItemMapper` | `com.jiyu.order.mapper.OrderItemMapper` | Mapper |
| `app/backend/src/main/java/com/jiyu/order/infrastructure/persistence/OrderMapper.java` | `com.jiyu.order.infrastructure.persistence.OrderMapper` | `com.jiyu.order.mapper.OrderMapper` | Mapper |
| `app/backend/src/main/java/com/jiyu/order/package-info.java` | `com.jiyu.order.package-info` | `com.jiyu.order.package-info` | root/package-info |
| `app/backend/src/main/java/com/jiyu/order/web/AdminOrderController.java` | `com.jiyu.order.web.AdminOrderController` | `com.jiyu.order.controller.AdminOrderController` | HTTP controller |
| `app/backend/src/main/java/com/jiyu/order/web/OrderController.java` | `com.jiyu.order.web.OrderController` | `com.jiyu.order.controller.OrderController` | HTTP controller |
| `app/backend/src/main/java/com/jiyu/order/web/OrderDtos.java` | `com.jiyu.order.web.OrderDtos` | `com.jiyu.order.dto.OrderDtos` | HTTP DTO/query |
| `app/backend/src/main/java/com/jiyu/product/application/AdminProductService.java` | `com.jiyu.product.application.AdminProductService` | `com.jiyu.product.service.AdminProductService` | service/business helper |
| `app/backend/src/main/java/com/jiyu/product/application/CategoryService.java` | `com.jiyu.product.application.CategoryService` | `com.jiyu.product.service.CategoryService` | service/business helper |
| `app/backend/src/main/java/com/jiyu/product/application/ProductQueryService.java` | `com.jiyu.product.application.ProductQueryService` | `com.jiyu.product.service.ProductQueryService` | service/business helper |
| `app/backend/src/main/java/com/jiyu/product/domain/ProductConstants.java` | `com.jiyu.product.domain.ProductConstants` | `com.jiyu.product.constants.ProductConstants` | business constant |
| `app/backend/src/main/java/com/jiyu/product/domain/ProductStatus.java` | `com.jiyu.product.domain.ProductStatus` | `com.jiyu.product.enums.ProductStatus` | business enum/constant |
| `app/backend/src/main/java/com/jiyu/product/domain/SkuStatus.java` | `com.jiyu.product.domain.SkuStatus` | `com.jiyu.product.enums.SkuStatus` | business enum/constant |
| `app/backend/src/main/java/com/jiyu/product/domain/StockLevel.java` | `com.jiyu.product.domain.StockLevel` | `com.jiyu.product.enums.StockLevel` | business enum/constant |
| `app/backend/src/main/java/com/jiyu/product/infrastructure/persistence/CategoryDO.java` | `com.jiyu.product.infrastructure.persistence.CategoryDO` | `com.jiyu.product.entity.CategoryDO` | persistent entity |
| `app/backend/src/main/java/com/jiyu/product/infrastructure/persistence/CategoryMapper.java` | `com.jiyu.product.infrastructure.persistence.CategoryMapper` | `com.jiyu.product.mapper.CategoryMapper` | Mapper |
| `app/backend/src/main/java/com/jiyu/product/infrastructure/persistence/ProductAdminPageRow.java` | `com.jiyu.product.infrastructure.persistence.ProductAdminPageRow` | `com.jiyu.product.projection.ProductAdminPageRow` | query projection |
| `app/backend/src/main/java/com/jiyu/product/infrastructure/persistence/ProductDO.java` | `com.jiyu.product.infrastructure.persistence.ProductDO` | `com.jiyu.product.entity.ProductDO` | persistent entity |
| `app/backend/src/main/java/com/jiyu/product/infrastructure/persistence/ProductMapper.java` | `com.jiyu.product.infrastructure.persistence.ProductMapper` | `com.jiyu.product.mapper.ProductMapper` | Mapper |
| `app/backend/src/main/java/com/jiyu/product/infrastructure/persistence/ProductPageRow.java` | `com.jiyu.product.infrastructure.persistence.ProductPageRow` | `com.jiyu.product.projection.ProductPageRow` | query projection |
| `app/backend/src/main/java/com/jiyu/product/infrastructure/persistence/ProductSkuDO.java` | `com.jiyu.product.infrastructure.persistence.ProductSkuDO` | `com.jiyu.product.entity.ProductSkuDO` | persistent entity |
| `app/backend/src/main/java/com/jiyu/product/infrastructure/persistence/ProductSkuMapper.java` | `com.jiyu.product.infrastructure.persistence.ProductSkuMapper` | `com.jiyu.product.mapper.ProductSkuMapper` | Mapper |
| `app/backend/src/main/java/com/jiyu/product/package-info.java` | `com.jiyu.product.package-info` | `com.jiyu.product.package-info` | root/package-info |
| `app/backend/src/main/java/com/jiyu/product/web/AdminProductController.java` | `com.jiyu.product.web.AdminProductController` | `com.jiyu.product.controller.AdminProductController` | HTTP controller |
| `app/backend/src/main/java/com/jiyu/product/web/AdminProductDtos.java` | `com.jiyu.product.web.AdminProductDtos` | `com.jiyu.product.dto.AdminProductDtos` | HTTP DTO/query |
| `app/backend/src/main/java/com/jiyu/product/web/CategoryController.java` | `com.jiyu.product.web.CategoryController` | `com.jiyu.product.controller.CategoryController` | HTTP controller |
| `app/backend/src/main/java/com/jiyu/product/web/ProductController.java` | `com.jiyu.product.web.ProductController` | `com.jiyu.product.controller.ProductController` | HTTP controller |
| `app/backend/src/main/java/com/jiyu/product/web/ProductDtos.java` | `com.jiyu.product.web.ProductDtos` | `com.jiyu.product.dto.ProductDtos` | HTTP DTO/query |
| `app/backend/src/main/java/com/jiyu/product/web/ProductQuery.java` | `com.jiyu.product.web.ProductQuery` | `com.jiyu.product.dto.ProductQuery` | HTTP DTO/query |
| `app/backend/src/main/java/com/jiyu/user/application/UserAccountService.java` | `com.jiyu.user.application.UserAccountService` | `com.jiyu.user.service.UserAccountService` | service/business helper |
| `app/backend/src/main/java/com/jiyu/user/domain/UserRole.java` | `com.jiyu.user.domain.UserRole` | `com.jiyu.user.enums.UserRole` | business enum/constant |
| `app/backend/src/main/java/com/jiyu/user/domain/UserStatus.java` | `com.jiyu.user.domain.UserStatus` | `com.jiyu.user.enums.UserStatus` | business enum/constant |
| `app/backend/src/main/java/com/jiyu/user/infrastructure/persistence/UserDO.java` | `com.jiyu.user.infrastructure.persistence.UserDO` | `com.jiyu.user.entity.UserDO` | persistent entity |
| `app/backend/src/main/java/com/jiyu/user/infrastructure/persistence/UserMapper.java` | `com.jiyu.user.infrastructure.persistence.UserMapper` | `com.jiyu.user.mapper.UserMapper` | Mapper |
| `app/backend/src/main/java/com/jiyu/user/package-info.java` | `com.jiyu.user.package-info` | `com.jiyu.user.package-info` | root/package-info |

映射决策：`web.*Controller → controller`；`web` 中 DTO/query → `dto`；业务 Service 和非配置辅助类 → `service`；Properties/Configuration/Initializer → `config`；Mapper/DO/Row → `mapper/entity/projection`；枚举 → `enums`，常量 → `constants`；auth/ai 存储 → `store`；auth 邮件 → `mail`；media 文件系统实现 → `storage`；公共 Redis 门面 → `common.redis`；`common.web/error/security/persistence/config` 是公共能力，按原 FQCN 保留。未有未归类孤岛。

## 4. 跨模块依赖清单

### 4.1 Java 源码跨业务引用

| 来源模块 | 文件 | 依赖模块 |
|---|---|---|
| `admin` | `com.jiyu.admin.application.AdminOverviewService` | `order` |
| `admin` | `com.jiyu.admin.application.AdminUserService` | `common,user` |
| `admin` | `com.jiyu.admin.infrastructure.persistence.AdminUserPageRow` | `user` |
| `admin` | `com.jiyu.admin.web.AdminOverviewController` | `common` |
| `admin` | `com.jiyu.admin.web.AdminOverviewDtos` | `order` |
| `admin` | `com.jiyu.admin.web.AdminUserController` | `common,user` |
| `admin` | `com.jiyu.admin.web.AdminUserDtos` | `user` |
| `ai` | `com.jiyu.ai.application.AiService` | `common` |
| `ai` | `com.jiyu.ai.infrastructure.redis.RedisAiQuotaStore` | `common` |
| `ai` | `com.jiyu.ai.web.AdminAiController` | `common` |
| `ai` | `com.jiyu.ai.web.AiController` | `common` |
| `auth` | `com.jiyu.auth.application.AdminAccountInitializer` | `user` |
| `auth` | `com.jiyu.auth.application.AuthService` | `common,user` |
| `auth` | `com.jiyu.auth.application.VerificationCodeService` | `common,user` |
| `auth` | `com.jiyu.auth.infrastructure.storage.RedisRefreshTokenStore` | `common` |
| `auth` | `com.jiyu.auth.infrastructure.storage.RedisVerificationCodeStore` | `common` |
| `auth` | `com.jiyu.auth.web.AuthController` | `common` |
| `auth` | `com.jiyu.auth.web.AuthDtos` | `user` |
| `cart` | `com.jiyu.cart.application.CartService` | `common,product` |
| `cart` | `com.jiyu.cart.infrastructure.persistence.CartItemDO` | `common` |
| `cart` | `com.jiyu.cart.web.CartController` | `common` |
| `community` | `com.jiyu.community.application.AdminContentService` | `common,user` |
| `community` | `com.jiyu.community.application.CommunityService` | `common,interaction,user` |
| `community` | `com.jiyu.community.infrastructure.persistence.ArticleDO` | `common` |
| `community` | `com.jiyu.community.infrastructure.persistence.CommentDO` | `common` |
| `community` | `com.jiyu.community.infrastructure.persistence.CommentMapper` | `interaction` |
| `community` | `com.jiyu.community.infrastructure.persistence.PostDO` | `common` |
| `community` | `com.jiyu.community.web.AdminContentController` | `common` |
| `community` | `com.jiyu.community.web.CommunityController` | `common` |
| `intent` | `com.jiyu.intent.application.PurchaseIntentService` | `common,product` |
| `intent` | `com.jiyu.intent.infrastructure.persistence.PurchaseIntentDO` | `common` |
| `intent` | `com.jiyu.intent.web.AdminPurchaseIntentController` | `common` |
| `intent` | `com.jiyu.intent.web.PurchaseIntentController` | `common` |
| `interaction` | `com.jiyu.interaction.application.InteractionService` | `common,community,product` |
| `interaction` | `com.jiyu.interaction.application.MeService` | `auth,common,community,product,user` |
| `interaction` | `com.jiyu.interaction.infrastructure.persistence.ContentLikeDO` | `common` |
| `interaction` | `com.jiyu.interaction.infrastructure.persistence.FavoriteDO` | `common` |
| `interaction` | `com.jiyu.interaction.infrastructure.persistence.MeCommentPageRow` | `community` |
| `interaction` | `com.jiyu.interaction.web.InteractionController` | `common` |
| `interaction` | `com.jiyu.interaction.web.MeController` | `auth,common,community,intent` |
| `interaction` | `com.jiyu.interaction.web.MeDtos` | `community,user` |
| `media` | `com.jiyu.media.application.MediaService` | `common` |
| `media` | `com.jiyu.media.infrastructure.persistence.MediaFileDO` | `common` |
| `media` | `com.jiyu.media.web.AdminMediaController` | `common` |
| `media` | `com.jiyu.media.web.MediaController` | `common` |
| `order` | `com.jiyu.order.application.OrderService` | `cart,common,product` |
| `order` | `com.jiyu.order.infrastructure.persistence.OrderDO` | `common` |
| `order` | `com.jiyu.order.infrastructure.persistence.OrderItemDO` | `common` |
| `order` | `com.jiyu.order.web.AdminOrderController` | `common` |
| `order` | `com.jiyu.order.web.OrderController` | `common` |
| `product` | `com.jiyu.product.application.AdminProductService` | `common` |
| `product` | `com.jiyu.product.application.ProductQueryService` | `common,interaction` |
| `product` | `com.jiyu.product.infrastructure.persistence.CategoryDO` | `common` |
| `product` | `com.jiyu.product.infrastructure.persistence.ProductDO` | `common` |
| `product` | `com.jiyu.product.infrastructure.persistence.ProductSkuDO` | `common` |
| `product` | `com.jiyu.product.web.AdminProductController` | `common` |
| `product` | `com.jiyu.product.web.CategoryController` | `common` |
| `product` | `com.jiyu.product.web.ProductController` | `common` |
| `product` | `com.jiyu.product.web.ProductQuery` | `common` |
| `user` | `com.jiyu.user.application.UserAccountService` | `common` |
| `user` | `com.jiyu.user.infrastructure.persistence.UserDO` | `common,community` |
| `user` | `com.jiyu.user.infrastructure.persistence.UserMapper` | `admin,community` |

这些依赖是 R0 记录的现状，不在本轮改成跨 Service 调用。重点风险：`order → cart/product` 的事务与库存顺序、`interaction → community/product/user/auth`、`community → interaction/user`、`user.UserMapper → admin` 投影。Controller 目前未直接注入 Mapper 的规则由后续迁移批次复核。

### 4.2 Mapper XML 完整类名

| 资源 | namespace | `type/resultType/javaType` 中的业务 FQCN |
|---|---|---|
| `app/backend/src/main/resources/mapper/admin/AdminOverviewMapper.xml` | `com.jiyu.admin.infrastructure.persistence.AdminOverviewMapper` | `com.jiyu.admin.infrastructure.persistence.AdminOverviewRow |
| `app/backend/src/main/resources/mapper/ai/AiCallLogMapper.xml` | `com.jiyu.ai.infrastructure.persistence.AiCallLogMapper` | `com.jiyu.ai.infrastructure.persistence.AiErrorCountRow, com.jiyu.ai.infrastructure.persistence.AiStatsRow, com.jiyu.ai.infrastructure.persistence.AiTrendRow |
| `app/backend/src/main/resources/mapper/ai/AiKnowledgeMapper.xml` | `com.jiyu.ai.infrastructure.persistence.AiKnowledgeMapper` | `com.jiyu.ai.infrastructure.persistence.ArticleSearchRow, com.jiyu.ai.infrastructure.persistence.ProductSearchRow |
| `app/backend/src/main/resources/mapper/ai/AiMessageMapper.xml` | `com.jiyu.ai.infrastructure.persistence.AiMessageMapper` | `com.jiyu.ai.infrastructure.persistence.AiMessageDO |
| `app/backend/src/main/resources/mapper/cart/CartItemMapper.xml` | `com.jiyu.cart.infrastructure.persistence.CartItemMapper` | `com.jiyu.cart.infrastructure.persistence.CartItemDO, com.jiyu.cart.infrastructure.persistence.CartItemRow |
| `app/backend/src/main/resources/mapper/community/CommentMapper.xml` | `com.jiyu.community.infrastructure.persistence.CommentMapper` | `com.jiyu.community.domain.CommentTargetType, com.jiyu.community.domain.ContentVisibilityStatus, com.jiyu.interaction.infrastructure.persistence.MeCommentPageRow |
| `app/backend/src/main/resources/mapper/community/PostMapper.xml` | `com.jiyu.community.infrastructure.persistence.PostMapper` | `com.jiyu.community.infrastructure.persistence.PostDO |
| `app/backend/src/main/resources/mapper/intent/PurchaseIntentMapper.xml` | `com.jiyu.intent.infrastructure.persistence.PurchaseIntentMapper` | `com.jiyu.intent.domain.PurchaseIntentStatus, com.jiyu.intent.domain.PurchaseIntentType, com.jiyu.intent.infrastructure.persistence.PurchaseIntentPageRow |
| `app/backend/src/main/resources/mapper/product/ProductPageQuery.xml` | `com.jiyu.product.infrastructure.persistence.ProductMapper` | `com.jiyu.product.infrastructure.persistence.ProductAdminPageRow, com.jiyu.product.infrastructure.persistence.ProductPageRow |
| `app/backend/src/main/resources/mapper/user/UserMapper.xml` | `com.jiyu.user.infrastructure.persistence.UserMapper` | `com.jiyu.admin.infrastructure.persistence.AdminUserPageRow, com.jiyu.user.domain.UserRole, com.jiyu.user.domain.UserStatus |

XML 迁移必须同步 namespace、resultType、resultMap/constructor 的 javaType；尤其 `community.CommentMapper.xml → interaction.MeCommentPageRow` 与 `user.UserMapper.xml → admin.AdminUserPageRow`。SQL、列顺序和构造参数顺序均不在 R0 修改。

## 5. HTTP 契约冻结盘点

### 5.1 端点清单（91）

| Controller | 方法 | 路径 | Java 方法 | 特殊契约 |
|---|---|---|---|---|
| `AdminOverviewController` | `GET` | `/api/admin/overview` | `getOverview` | 普通 JSON/HTTP |
| `AdminUserController` | `GET` | `/api/admin/users` | `list` | 普通 JSON/HTTP |
| `AdminUserController` | `PATCH` | `/api/admin/users/{id}/status` | `updateStatus` | 普通 JSON/HTTP |
| `AdminAiController` | `GET` | `/api/admin/ai/stats` | `stats` | 普通 JSON/HTTP |
| `AiController` | `GET` | `/api/ai/status` | `status` | 普通 JSON/HTTP |
| `AiController` | `POST` | `/api/ai/sessions` | `create` | 普通 JSON/HTTP |
| `AiController` | `GET` | `/api/ai/sessions` | `list` | 普通 JSON/HTTP |
| `AiController` | `GET` | `/api/ai/sessions/{id}` | `detail` | 普通 JSON/HTTP |
| `AiController` | `POST` | `/api/ai/sessions/{id}/messages` | `send` | 普通 JSON/HTTP |
| `AiController` | `POST` | `/api/ai/sessions/{id}/messages/stream` | `stream` | SSE (`text/event-stream`) |
| `AiController` | `DELETE` | `/api/ai/sessions/{id}` | `delete` | 普通 JSON/HTTP |
| `AuthController` | `POST` | `/api/auth/register` | `register` | 普通 JSON/HTTP |
| `AuthController` | `POST` | `/api/auth/send-verification-code` | `sendCode` | 普通 JSON/HTTP |
| `AuthController` | `POST` | `/api/auth/verify-email` | `verify` | 普通 JSON/HTTP |
| `AuthController` | `POST` | `/api/auth/password-reset/send-code` | `sendPasswordResetCode` | 普通 JSON/HTTP |
| `AuthController` | `POST` | `/api/auth/password-reset/confirm` | `resetPassword` | 普通 JSON/HTTP |
| `AuthController` | `POST` | `/api/auth/login` | `login` | 普通 JSON/HTTP |
| `AuthController` | `POST` | `/api/auth/refresh` | `refresh` | 普通 JSON/HTTP |
| `AuthController` | `POST` | `/api/auth/logout` | `logout` | 普通 JSON/HTTP |
| `AuthController` | `GET` | `/api/auth/me` | `me` | 普通 JSON/HTTP |
| `CartController` | `GET` | `/api/cart` | `list` | 普通 JSON/HTTP |
| `CartController` | `POST` | `/api/cart/items` | `add` | 普通 JSON/HTTP |
| `CartController` | `PATCH` | `/api/cart/items/{id}` | `update` | 普通 JSON/HTTP |
| `CartController` | `DELETE` | `/api/cart/items/{id}` | `remove` | 普通 JSON/HTTP |
| `CartController` | `DELETE` | `/api/cart` | `clear` | 普通 JSON/HTTP |
| `HealthController` | `GET` | `/api/health` | `health` | 普通 JSON/HTTP |
| `AdminContentController` | `GET` | `/api/admin/content/posts` | `listPosts` | 普通 JSON/HTTP |
| `AdminContentController` | `GET` | `/api/admin/content/articles` | `listArticles` | 普通 JSON/HTTP |
| `AdminContentController` | `GET` | `/api/admin/content/comments` | `listComments` | 普通 JSON/HTTP |
| `AdminContentController` | `PATCH` | `/api/admin/content/posts/{id}/visibility` | `setPostVisibility` | 普通 JSON/HTTP |
| `AdminContentController` | `PATCH` | `/api/admin/content/articles/{id}/visibility` | `setArticleVisibility` | 普通 JSON/HTTP |
| `AdminContentController` | `PATCH` | `/api/admin/content/comments/{id}/visibility` | `setCommentVisibility` | 普通 JSON/HTTP |
| `AdminContentController` | `DELETE` | `/api/admin/content/posts/{id}` | `deletePost` | 普通 JSON/HTTP |
| `AdminContentController` | `DELETE` | `/api/admin/content/articles/{id}` | `deleteArticle` | 普通 JSON/HTTP |
| `AdminContentController` | `DELETE` | `/api/admin/content/comments/{id}` | `deleteComment` | 普通 JSON/HTTP |
| `CommunityController` | `GET` | `/api/posts` | `listPosts` | 普通 JSON/HTTP |
| `CommunityController` | `GET` | `/api/posts/{id}` | `postDetail` | 普通 JSON/HTTP |
| `CommunityController` | `POST` | `/api/posts` | `createPost` | 普通 JSON/HTTP |
| `CommunityController` | `PUT` | `/api/posts/{id}` | `updatePost` | 普通 JSON/HTTP |
| `CommunityController` | `DELETE` | `/api/posts/{id}` | `deletePost` | 普通 JSON/HTTP |
| `CommunityController` | `PATCH` | `/api/posts/{id}/help-status` | `updateHelpStatus` | 普通 JSON/HTTP |
| `CommunityController` | `GET` | `/api/articles` | `listArticles` | 普通 JSON/HTTP |
| `CommunityController` | `GET` | `/api/articles/{id}` | `articleDetail` | 普通 JSON/HTTP |
| `CommunityController` | `POST` | `/api/articles` | `createArticle` | 普通 JSON/HTTP |
| `CommunityController` | `PUT` | `/api/articles/{id}` | `updateArticle` | 普通 JSON/HTTP |
| `CommunityController` | `DELETE` | `/api/articles/{id}` | `deleteArticle` | 普通 JSON/HTTP |
| `CommunityController` | `GET` | `/api/comments` | `listComments` | 普通 JSON/HTTP |
| `CommunityController` | `POST` | `/api/comments` | `createComment` | 普通 JSON/HTTP |
| `CommunityController` | `DELETE` | `/api/comments/{id}` | `deleteComment` | 普通 JSON/HTTP |
| `AdminPurchaseIntentController` | `GET` | `/api/admin/purchase-intents` | `list` | 普通 JSON/HTTP |
| `AdminPurchaseIntentController` | `PATCH` | `/api/admin/purchase-intents/{id}/status` | `updateStatus` | 普通 JSON/HTTP |
| `PurchaseIntentController` | `POST` | `/api/purchase-intents` | `create` | 普通 JSON/HTTP |
| `PurchaseIntentController` | `POST` | `/api/purchase-intents/{id}/cancel` | `cancel` | 普通 JSON/HTTP |
| `InteractionController` | `POST` | `/api/likes/toggle` | `toggleLike` | 普通 JSON/HTTP |
| `InteractionController` | `POST` | `/api/favorites/toggle` | `toggleFavorite` | 普通 JSON/HTTP |
| `MeController` | `GET` | `/api/me/profile` | `profile` | 普通 JSON/HTTP |
| `MeController` | `PATCH` | `/api/me/profile` | `updateProfile` | 普通 JSON/HTTP |
| `MeController` | `POST` | `/api/me/password` | `changePassword` | 普通 JSON/HTTP |
| `MeController` | `POST` | `/api/me/email/send-code` | `sendEmailCode` | 普通 JSON/HTTP |
| `MeController` | `PATCH` | `/api/me/email` | `changeEmail` | 普通 JSON/HTTP |
| `MeController` | `GET` | `/api/me/posts` | `posts` | 普通 JSON/HTTP |
| `MeController` | `GET` | `/api/me/articles` | `articles` | 普通 JSON/HTTP |
| `MeController` | `GET` | `/api/me/favorites` | `favorites` | 普通 JSON/HTTP |
| `MeController` | `GET` | `/api/me/stats` | `stats` | 普通 JSON/HTTP |
| `MeController` | `GET` | `/api/me/purchase-intents` | `purchaseIntents` | 普通 JSON/HTTP |
| `MeController` | `GET` | `/api/me/comments` | `comments` | 普通 JSON/HTTP |
| `AdminMediaController` | `GET` | `/api/admin/media` | `list` | 普通 JSON/HTTP |
| `AdminMediaController` | `DELETE` | `/api/admin/media/{id}` | `delete` | 普通 JSON/HTTP |
| `AdminMediaController` | `GET` | `/api/admin/media/orphans/preview` | `previewOrphans` | 普通 JSON/HTTP |
| `AdminMediaController` | `POST` | `/api/admin/media/orphans/cleanup` | `cleanupOrphans` | 普通 JSON/HTTP |
| `MediaController` | `POST` | `/api/media` | `upload` | multipart/form-data |
| `MediaController` | `GET` | `/api/media/{id}` | `read` | 普通 JSON/HTTP |
| `MediaController` | `DELETE` | `/api/media/{id}` | `delete` | 普通 JSON/HTTP |
| `AdminOrderController` | `GET` | `/api/admin/orders` | `list` | 普通 JSON/HTTP |
| `AdminOrderController` | `GET` | `/api/admin/orders/{id}` | `detail` | 普通 JSON/HTTP |
| `AdminOrderController` | `POST` | `/api/admin/orders/{id}/ship` | `ship` | 普通 JSON/HTTP |
| `AdminOrderController` | `POST` | `/api/admin/orders/{id}/complete` | `complete` | 普通 JSON/HTTP |
| `OrderController` | `POST` | `/api/orders` | `create` | 普通 JSON/HTTP |
| `OrderController` | `GET` | `/api/orders` | `list` | 普通 JSON/HTTP |
| `OrderController` | `GET` | `/api/orders/{id}` | `detail` | 普通 JSON/HTTP |
| `OrderController` | `POST` | `/api/orders/{id}/pay` | `pay` | 普通 JSON/HTTP |
| `OrderController` | `POST` | `/api/orders/{id}/cancel` | `cancel` | 普通 JSON/HTTP |
| `AdminProductController` | `GET` | `/api/admin/products` | `page` | 普通 JSON/HTTP |
| `AdminProductController` | `GET` | `/api/admin/products/{id}` | `detail` | 普通 JSON/HTTP |
| `AdminProductController` | `PUT` | `/api/admin/products/{id}` | `update` | 普通 JSON/HTTP |
| `AdminProductController` | `PATCH` | `/api/admin/products/{id}/recommendation` | `updateRecommendation` | 普通 JSON/HTTP |
| `AdminProductController` | `GET` | `/api/admin/products/{id}/skus` | `skus` | 普通 JSON/HTTP |
| `AdminProductController` | `PUT` | `/api/admin/products/{productId}/skus/{skuId}` | `updateSku` | 普通 JSON/HTTP |
| `CategoryController` | `GET` | `/api/categories` | `list` | 普通 JSON/HTTP |
| `ProductController` | `GET` | `/api/products` | `page` | 普通 JSON/HTTP |
| `ProductController` | `GET` | `/api/products/{id}` | `detail` | 普通 JSON/HTTP |

说明：`MediaController.upload` 的 `@PostMapping` 未写路径，实际路径为类级 `/api/media`，消费 `multipart/form-data`；上表已按实际路由记录。其余端点按类级与方法级注解合成，路径、方法、返回信封不作变更。

### 5.2 三类行为契约

- 普通 JSON：保留 `ApiResponse`、业务错误码、验证约束、分页/排序、boolean/null/枚举/时间/金额字段；不把 HTTP 200 业务错误改成 4xx。
- SSE：`POST /api/ai/sessions/{id}/messages/stream` 保留 `text/event-stream`。成功事件顺序为一个或多个 `event:delta`（数据 `{"text":"..."}`）后一个 `event:done`（`messageId`、`sources`、`promptTokens`、`completionTokens`）。请求体在进入服务前经过 `@Valid`：在已通过认证且不受强制改密限制的前提下，`content` 为空或超过 2000 字符时由 `AiController`/`AiDtos.SendMessageRequest` 约束拒绝，契约是 HTTP `400`，不是 SSE `event:error`；无令牌时安全链先返回 HTTP `401`，有效令牌但要求强制改密时先返回 HTTP `403`、`PASSWORD_CHANGE_REQUIRED`，二者均不会进入请求体校验。当前 R0 测试盘点未找到这三个前置/请求体组合的直接 MockMvc 断言，保留为静态来源证据。已进入服务的业务守卫（例如未配置模型、配额不足、会话归属失败）和运行期上游失败才通过 `event:error`（`code`、`message`）后完成响应。客户端断开、`SseEmitter` completion、上游异常或超时走取消/失败清理，**不发送 `event:cancel`**。源码意图包含释放上游订阅、保存已收到片段和记录失败；其中连接取消测试目前只直接断言测试替身的取消标志，未直接断言真实 emitter 下的 partial/incomplete/日志持久化。证据：`app/backend/src/main/java/com/jiyu/ai/web/AiController.java:58-61`、`app/backend/src/main/java/com/jiyu/ai/web/AiDtos.java:23-25,43-50`、`app/backend/src/main/java/com/jiyu/ai/application/AiService.java:261-340`、`app/backend/src/test/java/com/jiyu/ai/AiIntegrationTest.java:347-430`、`app/backend/src/main/java/com/jiyu/common/security/JwtAuthenticationFilter.java:48-77`、`app/backend/src/test/java/com/jiyu/auth/AuthIntegrationTest.java:167-177`。
- 媒体：`POST /api/media` 上传、`GET /api/media/{id}` 读取、`DELETE /api/media/{id}` 删除，保留 Range/响应头、文件系统路径 `var/media`、引用保护和 GC 事务配合。

### 5.3 代表性请求/响应冻结样本

以下样本只使用测试夹具白名单值、`<id>` 和 `<ISO-8601>` 占位符，不记录真实 token、用户资料或聊天正文；迁移前后只比较结构、字段名、状态码和业务码。

| 类别 | 脱敏请求 | 预期证据（结构/状态） | 现有定位 |
|---|---|---|---|
| JSON 正常 + 推荐分页/库存聚合 | `GET /api/products?categoryId=<categoryId>&keyword=<keywordSuffix>&sort=recommended&page=2&size=2`（与测试夹具同一 `categoryId`、关键字后缀） | `200`；`total=7`；第 2 页第 1 项为 `<onSaleId>`，`priceMinCents=1000`、`priceMaxCents=4000`、`stockLevel="SUFFICIENT"`；响应不暴露 `stock`。第 1 页的禁用 SKU/无 SKU 行分别为 `OUT_OF_STOCK`/无价格，属于同一测试方法的另一断言，不与本样本混用。 | `ProductIntegrationTest.recommendedPaginationShouldKeepTotalsSkuAggregationAndUnavailableRowsExcluded`（测试源码约 103-117 行） |
| JSON 正常 + 缺省参数 | `GET /api/products`（省略所有查询参数） | `200`；绑定后 `page=1`、`size=12`、`sort="default"`；其余筛选条件为空。该行是静态契约样本，当前 ProductIntegrationTest 主要显式传入参数，未找到完全省略参数的直接断言。 | `app/backend/src/main/java/com/jiyu/common/web/PageQuery.java:9-13`、`app/backend/src/main/java/com/jiyu/product/web/ProductQuery.java:14-18`、`app/backend/src/main/java/com/jiyu/product/web/ProductController.java:27-30` |
| JSON 业务错误 | `POST /api/cart/items`，`{"skuId":"<availableSkuId>","quantity":1}`（库存已达到上限） | `200`；`code=INSUFFICIENT_STOCK`，`data=null`，时间戳为 ISO-8601 | `CartIntegrationTest.addListUpdateRemoveAndClearShouldRespectAvailabilityAndQuantityLimits` |
| JSON 校验错误 | `GET /api/products?page=0` 或 `size=51` | `400`；`code=VALIDATION_ERROR`，不得执行分页 SQL | `ProductIntegrationTest.categoriesListEnabledAndProductsFilterSortDetailWithoutStockLeak` |
| SSE 请求体校验（HTTP 400） | 已认证且不受强制改密限制：`POST /api/ai/sessions/<id>/messages/stream`，`{"content":""}`；或 `{"content":"<超过2000字符>"}` | `400`；请求在进入 `AiService` 前被 `@NotBlank/@Size(max=2000)` 拒绝，不产生 SSE `event:error`。无令牌同一 URL 先由安全链返回 `401`；有效令牌但要求强制改密先返回 `403`、`PASSWORD_CHANGE_REQUIRED`，不会进入请求体校验；当前盘点未找到这三个组合的直接 MockMvc 断言 | `AiController.java:58-61`、`AiDtos.java:23-25`、`JwtAuthenticationFilter.java:48-77`、`AuthIntegrationTest.java:167-177`、全局校验错误处理；测试定位为静态证据，非运行断言 |
| 权限错误 | 普通 USER `GET /api/admin/products` | `403`；安全处理器返回权限错误结构；ADMIN 同路由为 `200` 且 `recommended=false/true` 保持 boolean | `AdminProductIntegrationTest.adminCanFilterRecommendAndEditProductAndSkuWithVersion` |
| SSE 成功 | `POST /api/ai/sessions/<id>/messages/stream`，`{"content":"请流式回答"}` | `text/event-stream`；`event:delta` × N，数据 `{"text":"..."}`，随后 `event:done`，数据含 `messageId/sources/promptTokens/completionTokens`；助手正文按 delta 拼接落库 | `AiIntegrationTest.streamEmitsDeltasThenDoneAndPersistsAssistant`、`AiService.handleStreamResponse/finishStreamSuccess` |
| SSE 错误/取消 | 同上；模型中途失败或客户端主动完成连接 | 模型运行期失败直接发送 `event:error`，数据含 `code/message`；客户端主动完成不发送 `event:cancel`。`streamFailureSavesReceivedDeltaAsIncompleteAndLogsFailure` 直接断言失败事件、部分正文、`incomplete=true` 和错误日志；`stoppingStreamCancelsUpstreamAndPersistsPartialAnswer` 当前只直接断言 fake model 的 `streamCancelled()` 标志及完成路径，未断言 partial/incomplete/日志，因此真实连接取消后的持久化仍属待补证据。 | `AiIntegrationTest.streamFailureSavesReceivedDeltaAsIncompleteAndLogsFailure`、`AiIntegrationTest.stoppingStreamCancelsUpstreamAndPersistsPartialAnswer`、`AiService` 清理路径 |
| 媒体 Range | `GET /api/media/<id>`，Header `Range: bytes=0-2` | `206`；`Content-Range: bytes 0-2/24`，正文为首 3 bytes；非法/多 Range 为 `416`，`Content-Range: bytes */24` | `MediaIntegrationTest.videoSupportsRangeRead`、`malformedAndMultiRangeHeadersReturn416InsteadOf500` |

时间戳、数据库生成 ID、测试随机后缀、JWT 值和文件绝对路径均按白名单归一化；上述样本是迁移比较口径，不宣称新增 OpenAPI 或浏览器录制。

## 6. 测试盘点与环境证据

### 6.1 测试文件与方法数

| 测试文件 | `@Test` 等方法数 | 类型/关注点 |
|---|---:|---|
| `app/backend/src/test/java/com/jiyu/AbstractIntegrationTest.java` | 0 | 基类：Spring 上下文、test profile、事务、AiTestConfiguration |
| `app/backend/src/test/java/com/jiyu/account/AccountIntegrationTest.java` | 5 | 模块集成/单元覆盖；迁移后需保持断言 |
| `app/backend/src/test/java/com/jiyu/admin/AdminUserIntegrationTest.java` | 3 | 模块集成/单元覆盖；迁移后需保持断言 |
| `app/backend/src/test/java/com/jiyu/ai/AiConfigurationGuardTest.java` | 1 | 模块集成/单元覆盖；迁移后需保持断言 |
| `app/backend/src/test/java/com/jiyu/ai/AiIntegrationTest.java` | 22 | AI：会话、配额、SSE、取消、错误 |
| `app/backend/src/test/java/com/jiyu/auth/AdminAccountInitializerTest.java` | 1 | 模块集成/单元覆盖；迁移后需保持断言 |
| `app/backend/src/test/java/com/jiyu/auth/AuthIntegrationTest.java` | 9 | 认证：注册、验证码、刷新/吊销、禁用账号、限流 |
| `app/backend/src/test/java/com/jiyu/auth/infrastructure/storage/AuthRedisKeysTest.java` | 1 | 模块集成/单元覆盖；迁移后需保持断言 |
| `app/backend/src/test/java/com/jiyu/auth/infrastructure/storage/InMemoryAuthStoreConcurrencyTest.java` | 2 | 并发：内存验证码/存储替身 |
| `app/backend/src/test/java/com/jiyu/cart/CartConcurrencyIntegrationTest.java` | 1 | 并发：独立线程 TransactionTemplate、提交后清理策略需保留 |
| `app/backend/src/test/java/com/jiyu/cart/CartIntegrationTest.java` | 3 | 购物车：可见性、加购、冲突和上限 |
| `app/backend/src/test/java/com/jiyu/common/security/JwtTokenProviderTest.java` | 6 | 安全：RS256、claims、密钥配置 |
| `app/backend/src/test/java/com/jiyu/common/web/GlobalExceptionHandlerTest.java` | 6 | 模块集成/单元覆盖；迁移后需保持断言 |
| `app/backend/src/test/java/com/jiyu/community/AdminContentIntegrationTest.java` | 2 | 模块集成/单元覆盖；迁移后需保持断言 |
| `app/backend/src/test/java/com/jiyu/community/CommunityIntegrationTest.java` | 7 | 模块集成/单元覆盖；迁移后需保持断言 |
| `app/backend/src/test/java/com/jiyu/intent/PurchaseIntentIntegrationTest.java` | 4 | 模块集成/单元覆盖；迁移后需保持断言 |
| `app/backend/src/test/java/com/jiyu/interaction/InteractionIntegrationTest.java` | 7 | 模块集成/单元覆盖；迁移后需保持断言 |
| `app/backend/src/test/java/com/jiyu/media/MediaIntegrationTest.java` | 15 | 媒体：上传、Range、引用保护、GC |
| `app/backend/src/test/java/com/jiyu/order/AdminOrderIntegrationTest.java` | 3 | 模块集成/单元覆盖；迁移后需保持断言 |
| `app/backend/src/test/java/com/jiyu/order/OrderIntegrationTest.java` | 7 | 订单：幂等、锁、支付/取消、库存和金额 |
| `app/backend/src/test/java/com/jiyu/product/AdminProductIntegrationTest.java` | 3 | 模块集成/单元覆盖；迁移后需保持断言 |
| `app/backend/src/test/java/com/jiyu/product/ProductIntegrationTest.java` | 3 | 模块集成/单元覆盖；迁移后需保持断言 |
| `app/backend/src/test/java/com/jiyu/user/infrastructure/persistence/UserMapperIntegrationTest.java` | 2 | 模块集成/单元覆盖；迁移后需保持断言 |

- 自动化测试合计：113 tests，0 failures，0 errors，0 skipped（22 份 Surefire 报告；`AbstractIntegrationTest` 本身无测试方法）。
- 集成测试均由 `@ActiveProfiles("test")` 指向 `jdbc:postgresql://localhost:5432/jiyu_test`；本次未连接主库 `jiyu`，未执行 reset SQL。
- `AbstractIntegrationTest` 的类级 `@Transactional` 只绑定测试线程；并发购物车测试显式为每个工作线程创建 `TransactionTemplate`，不能在迁移时统一改回基类事务或假设自动回滚。

### 6.2 Redis 环境边界与待验安排

- R0 测试环境**没有建立或验证隔离 Redis 实例**。`application-test.yml` 未配置 `spring.data.redis`；`test` profile 由 `@Profile("test")` 装配 `InMemoryAuthRateLimitStore`、`InMemoryRefreshTokenStore`、`InMemoryVerificationCodeStore`、`InMemoryAiQuotaStore`，因此 113 条测试覆盖的是数据库/HTTP 和内存替身语义，不足以证明生产 Redis 实现。
- 生产/dev 配置指向环境变量提供的 Redis host/port/database（默认 host `localhost`、database `0`）；R0 未连接该实例，也未对共享 Redis 执行写入、删除、flush 或 TTL 试验。
- 待验安排：由所有者提供独立 Redis 实例或明确隔离 database/凭据后，单独执行 Redis 实现 smoke：键名哈希化、TTL、Lua 原子验证码计数/惩罚、刷新令牌吊销、AI 日配额 `INCR+EXPIRE`；记录实例隔离证明和清理范围。未获环境协助前保持阻塞，不安装中间件、不改配置、不把内存测试结果包装为 Redis 通过。

### 6.3 实际命令与结果

| 命令 | 结果 |
|---|---|
| `git status --short --untracked-files=all`、`git branch --show-current`、`git rev-parse HEAD` | 分支/HEAD/既有改动已记录；无 reset/clean/stash |
| `mvn help:effective-pom -Doutput=%TEMP%\jiyu-effective-pom.xml -DskipTests`（`app/backend`） | exit 0；有效 POM 生成成功；无 `spotless-maven-plugin` |
| `mvn -q verify`（`app/backend`） | exit 0；连接 `jiyu_test`；Flyway 25/25 已验证；113/0/0/0 |
| `mvn spotless:check` | 未执行；POM 未声明插件，不能伪造格式门禁结果 |
| `scripts/reset-jiyu-test.sql` | 未执行 |

### 6.3 测试运行留白

- Maven 日志出现 PostgreSQL 18.6 高于当前 Flyway 已测试上限 17 的提示，但迁移校验和测试均成功；该环境差异留给审核判断。
- 测试日志包含预期的异常处理和媒体非空目录残留场景，Surefire 结果仍为全绿；不将其包装成新缺陷修复。
- 未运行浏览器冒烟、真实模型调用或媒体生产目录操作；R0 不要求这些动作。

## 7. 规则同步

- 已更新 `docs/rules/代码质量规范-v1.md` §4.1：MVC 目标目录、Controller/Service/Mapper 边界、DTO/entity/projection/store 等职责，以及迁移期旧包限制。
- 同文件排版与落地状态同步记录有效 POM 未配置 Spotless，移除“已上线”的不实事实；未添加插件或格式化全仓。
- 已更新 `docs/rules/开发协作规则-v1.md` 的交付清单和推荐阅读顺序：Flyway → entity/enums/constants/projection → mapper → service/store/config/storage/mail → dto → controller → tests → frontend。

## 8. 阻塞项与待确认

1. 所有者确认 15 个既有已跟踪修改、80 个未跟踪文件的归属和本地归档方式；在此之前不移动文件。
2. 所有者确认是否接受当前 `jiyu_test` 环境证据及 PostgreSQL 18.6/Flyway 提示；不需要扩大 R0 范围。
3. Claude 审核逐文件映射、跨模块依赖、91 条端点和 113 条测试结果；审核前停止，不进入 R1。

## 9. R0 交付状态

R0 的盘点和文档同步已完成，业务代码未迁移，未提交、未推送。等待 Claude 审核。

## 10. R0 返修说明（F1–F6）

> 本节为执行者在原记录末尾追加的返修事实，不修改 `DDD转MVC-R0基线与迁移映射-v1-review.md` 的审核结论或放行判断。

### 10.1 本次文件清单

| 文件 | 返修内容 |
|---|---|
| `docs/plan/DDD转MVC-R0基线与迁移映射-v1.md` | 修正 F1/F2 映射；补充 F3 SSE 实际协议；补充 F4 脱敏请求/响应样本；补充 F5 Redis 环境边界与待验安排；同步备份统计；追加本节 |
| `docs/rules/代码质量规范-v1.md` | 修正 F6：格式检查表、Codex 默认约束和 Spotless 验收段均改为“插件配置获批前待建立，不执行/不宣称通过” |

未修改审核记录；未修改任何 Java、XML、测试源码、POM、数据库迁移、Redis 配置或前端业务文件。

### 10.2 F1–F6 修正事实

- **F1**：`common.web` 的 `ApiResponse`、`GlobalExceptionHandler`、`HealthController`、`HealthResponse`、`PageQuery`、`PageResult` 目标 FQCN 均恢复为原包并标记“公共 HTTP 能力，保留”；common 的 config/error/persistence/security 类型补齐明确的保留职责。
- **F2**：`ProductConstants` 目标改为 `com.jiyu.product.constants.ProductConstants`，映射决策摘要同步区分 `enums` 与 `constants`。
- **F3**：SSE 记录改为实际 `delta → done` 成功事件、`error` 失败事件；明确 payload 字段、没有 `event:cancel`、连接取消/超时/上游异常的清理和 partial `incomplete=true` 行为，并引用 `AiService`、`AiDtos` 与 `AiIntegrationTest` 定位。
- **F4**：新增 7 类脱敏冻结样本：商品分页/boolean、购物车业务错误、分页校验错误、管理端权限、SSE 成功、SSE 错误/取消、媒体 Range；每项给出请求、状态/字段口径和现有测试方法定位，值采用 `<id>`/`<ISO-8601>` 白名单占位。
- **F5**：记录 test profile 使用四个内存 Store，113 条测试不等价于生产 Redis 验证；记录 dev Redis 配置现状、未连接共享实例的边界，以及需所有者提供隔离实例/凭据后执行的键名、TTL、Lua 原子计数、吊销和配额 smoke 安排。
- **F6**：规则中的 Spotless 检查表、默认约束和验收段已全部改为条件式说明；当前有效 POM 未声明插件，仍不执行 `spotless:check/apply`、不安装插件、不格式化全仓。

### 10.3 返修证据与复核结果

- 静态复核：映射表中 common 公共类型目标 FQCN 与 `ProductConstants` 目标已逐行核对；SSE 事件名和 payload 与 `AiService`/`AiDtos`/测试源码一致。
- 证据补充：代表性样本全部引用现有测试方法；没有新增测试、没有写入真实 token、用户资料、聊天正文或媒体绝对路径。
- 规范复核：`rg -n 'spotless|Spotless' docs/rules/代码质量规范-v1.md` 的所有当前指令均声明插件未配置时不得执行或宣称通过。
- 工作区保护：原有业务改动仍保留；R0 返修只产生上述文档变更。未重新运行 Maven、未连接数据库、未连接 Redis，沿用原 R0 的 `mvn -q verify` 证据及 Review 对 Surefire 的独立核验边界。

### 10.4 剩余阻塞与停止点

1. 所有者仍需确认既有未提交工作及正式归档方式；外部备份不等于 Git 基线。
2. 隔离 Redis 环境仍未提供；在环境协助前不做生产 Redis smoke，不安装中间件，不改配置。
3. 不执行 R1，不移动业务代码，不自动 commit/push；本次返修完成后交 Claude 复审。

## 11. R0 第二次返修说明（R2-1 至 R2-4）

> 本节为针对审核记录 R2-1 至 R2-4 的第二次返修事实；保留第 10 节 F1–F6 历史和审核记录原结论，不执行 R1。

### 11.1 修正内容与证据归属

- **R2-1 契约边界**：补充 `AiController` 的 `@Valid`、`AiDtos.SendMessageRequest` 的 `@NotBlank/@Size(max=2000)` 证据，明确空内容/超长内容在进入服务前返回 HTTP `400`。将已进入服务的业务守卫和运行期上游失败限定为 SSE `event:error`。同时标记当前测试盘点未找到空内容/超长内容 stream 请求的直接 MockMvc 断言，避免把静态来源当成运行证据。
- **R2-2 商品样本**：删除原先把第 1 页请求和第 2 页价格/库存期望混用的样本，改为 `categoryId + keyword + sort=recommended + page=2 + size=2` 的单一测试夹具场景；期望值固定为 `total=7`、第 2 页首项 `<onSaleId>`、价格 1000/4000 分、`SUFFICIENT`。第 1 页不可售行仅作为同一测试方法中的独立断言说明。
- **R2-3 缺省参数**：新增省略参数的 `GET /api/products` 样本，记录 `PageQuery` 的 `page=1,size=12` 和 `ProductQuery` 的 `sort="default"` 默认值，并明确这是源码静态证据；现有产品集成测试以显式参数为主，不把它包装成直接测试覆盖。
- **R2-4 取消证据**：将“源码清理意图”“失败测试的直接断言”“取消测试当前实际断言”分开。`streamFailureSavesReceivedDeltaAsIncompleteAndLogsFailure` 直接覆盖运行期失败的 partial/incomplete/log；`stoppingStreamCancelsUpstreamAndPersistsPartialAnswer` 当前只断言 fake 上游取消标志和完成路径，未直接证明真实连接取消后的 partial/incomplete/log 持久化，后者留作后续补证据。

第 10 节中将取消清理与 partial 持久化并列概括的句子保留为第一次返修历史；本节及第 5.2、5.3 节的来源分层是当前 R0 契约口径，已取代该处可能产生的“取消测试已直接证明完整持久化”解读。

### 11.2 本次范围与核查

- 本次仅修改 `docs/plan/DDD转MVC-R0基线与迁移映射-v1.md` 的契约说明、样本和证据归属，并追加本节；未修改审核记录、规则文档、Java/XML/测试源码、POM、数据库迁移、Redis 配置或前端业务文件。
- 已做静态复核：核对 `AiController`/`AiDtos`/`AiService`、`ProductQuery`/`PageQuery`、`ProductIntegrationTest` 和 `AiIntegrationTest` 的方法与断言定位；执行文档差异空白检查。未重新运行 Maven、未连接数据库或 Redis。
- 保留所有既有未提交改动；不执行 R1，不移动业务代码，不自动 commit 或 push。完成本次 R2 返修后停止，交 Claude 复审。

### 11.3 仍待审核确认

1. 所有者确认既有未提交工作和正式归档方式。
2. 隔离 Redis 环境及真实连接取消的端到端持久化证据仍未提供。
3. R0 审核结论仍以 `docs/plan/DDD转MVC-R0基线与迁移映射-v1-review.md` 为准，本节不改变其放行判断。

## 12. 本地基线提交范围与敏感信息核查（2026-10-31）

### 12.1 敏感信息核查结论

- 对拟纳入文件逐项检查私钥块、真实 access/refresh token、API key、密码、Authorization/Bearer 值、数据库/Redis 凭据和个人资料；未发现可提交的真实敏感值。
- `app/backend/src/main/resources/application-dev.yml` 只新增 `${JWT_PRIVATE_KEY:}`、`${JWT_PUBLIC_KEY:}`、`${JWT_ISSUER:...}`、`${JWT_AUDIENCE:...}`、`${JWT_KEY_ID:...}` 环境变量占位，不含密钥值。
- 并发测试和集成测试使用随机后缀、`example.com` 地址、测试密码/测试图片 URL 与本地测试数据库对象；MVC 文档、审核记录和规范只使用占位符、路径、错误码及环境变量名。

### 12.2 本次本地基线提交的精确文件清单

以下 20 个文件纳入本地基线提交：

1. `app/backend/src/main/java/com/jiyu/cart/application/CartService.java`
2. `app/backend/src/main/java/com/jiyu/cart/infrastructure/persistence/CartItemMapper.java`
3. `app/backend/src/main/java/com/jiyu/common/error/ErrorCode.java`
4. `app/backend/src/main/java/com/jiyu/common/security/JwtTokenProvider.java`
5. `app/backend/src/main/java/com/jiyu/order/application/OrderService.java`
6. `app/backend/src/main/java/com/jiyu/product/domain/ProductConstants.java`
7. `app/backend/src/main/java/com/jiyu/product/infrastructure/persistence/ProductMapper.java`
8. `app/backend/src/main/java/com/jiyu/product/web/AdminProductDtos.java`
9. `app/backend/src/main/resources/application-dev.yml`
10. `app/backend/src/test/java/com/jiyu/cart/CartConcurrencyIntegrationTest.java`
11. `app/backend/src/test/java/com/jiyu/cart/CartIntegrationTest.java`
12. `app/backend/src/test/java/com/jiyu/common/security/JwtTokenProviderTest.java`
13. `app/backend/src/test/java/com/jiyu/order/OrderIntegrationTest.java`
14. `app/backend/src/test/java/com/jiyu/product/AdminProductIntegrationTest.java`
15. `docs/README.md`
16. `docs/plan/DDD转MVC重构行动指南-v1.md`
17. `docs/plan/DDD转MVC-R0基线与迁移映射-v1-review.md`
18. `docs/plan/DDD转MVC-R0基线与迁移映射-v1.md`
19. `docs/rules/代码质量规范-v1.md`
20. `docs/rules/开发协作规则-v1.md`

第一个本地基线提交 `6e413f1b17cc1f4667f7f474bec66c974761dd90` 的 20 文件清单保留为历史事实。此前误列为排除项的 `app/frontend/apps/web/src/views/me/MeView.vue` 已经所有者确认并纳入补充提交 `a641be60347a9a236e26d4e944576318da0d47a7`（2026-11-01 评审核实并同步状态）；其余排除项仍为 `app/backend/src/main/resources/http-client.env.json`、`tmp/` 全部内容、`docs/design/` 设计资产、`docs/kb/` 知识库资产、前端计划文档及其他无关既有改动。

## 13. MeView.vue 补充归档记录（已完成，2026-11-01 评审核实）

- 补充提交：`a641be60347a9a236e26d4e944576318da0d47a7`，父提交为 `6e413f1b17cc1f4667f7f474bec66c974761dd90`；未 amend 或重写原提交。
- `app/frontend/apps/web/src/views/me/MeView.vue` 已归档原有修改版本，未做业务改写；工作区文件与 R0 外部快照 SHA-256 均为 `ECA8A29486CC66CF60D0CECBA8643DEE3CA17093C9D8041E652E6DA65A8C0D99`，大小均为 42,896 bytes。
- 敏感信息复核未发现私钥块、真实 token、API key、Bearer 值或 JWT 环境变量；文件中的密码/邮箱字段是表单绑定和变量名，不含凭据值。
- 补充提交范围：本文件、本文档本节归档记录，以及本轮已更新的 `docs/plan/DDD转MVC-R0基线与迁移映射-v1-review.md` 收口审核记录；不 amend `6e413f1`，不推送远端。
- 评审已核实精确文件清单为 `app/frontend/apps/web/src/views/me/MeView.vue`、`docs/plan/DDD转MVC-R0基线与迁移映射-v1.md`、`docs/plan/DDD转MVC-R0基线与迁移映射-v1-review.md`，没有混入其他文件。核验时已跟踪工作区与暂存区均无差异；`http-client.env.json`、`tmp/`、设计/知识库资产、前端计划文档继续保持未跟踪，未纳入基线。
- 本节完成状态由评审于 2026-11-01 根据实际 Git 提交同步，不表示执行者在创建提交前已知道自身 SHA。本次状态同步与最终审核结论属于后续文档改动，尚未提交；不要求为此再生成一轮基线补充提交。

## 14. R1 执行记录：公共 Redis 门面与配置类型归位（2026-11-01）

> R0 已通过审核后，按行动指南仅执行 R1。开工基线为 `a641be60347a9a236e26d4e944576318da0d47a7`，当前分支为 `refactor/ddd-to-mvc`。本节是执行记录，不改变两份审核文档的未提交更新或评审结论。

### 14.1 迁移范围

- 公共 Redis 门面仅由 `com.jiyu.common.infrastructure.redis` 归位到 `com.jiyu.common.redis`。
- AI、Auth、Media 的配置/属性/初始化器分别归位到各模块 `.config`；公共 `common.config`、`common.security`、`JwtProperties` 保留原包。
- 保持属性前缀、默认值、profile、Bean 名、初始化时机、JWT/安全逻辑、Redis 键格式与 TTL、SQL、数据库结构和业务方法不变。

### 14.2 文件移动清单

| 原路径 | 新路径 | 变更性质 |
|---|---|---|
| `app/backend/src/main/java/com/jiyu/common/infrastructure/redis/RedisStringStore.java` | `app/backend/src/main/java/com/jiyu/common/redis/RedisStringStore.java` | 仅包归位 |
| `app/backend/src/main/java/com/jiyu/ai/application/AiProperties.java` | `app/backend/src/main/java/com/jiyu/ai/config/AiProperties.java` | 仅包归位 |
| `app/backend/src/main/java/com/jiyu/ai/infrastructure/AiConfiguration.java` | `app/backend/src/main/java/com/jiyu/ai/config/AiConfiguration.java` | 仅包归位 |
| `app/backend/src/main/java/com/jiyu/auth/application/AdminAccountInitializer.java` | `app/backend/src/main/java/com/jiyu/auth/config/AdminAccountInitializer.java` | 仅包归位 |
| `app/backend/src/main/java/com/jiyu/auth/application/AdminProperties.java` | `app/backend/src/main/java/com/jiyu/auth/config/AdminProperties.java` | 仅包归位 |
| `app/backend/src/main/java/com/jiyu/auth/application/AuthPropertiesConfiguration.java` | `app/backend/src/main/java/com/jiyu/auth/config/AuthPropertiesConfiguration.java` | 仅包归位 |
| `app/backend/src/main/java/com/jiyu/auth/application/AuthSecurityProperties.java` | `app/backend/src/main/java/com/jiyu/auth/config/AuthSecurityProperties.java` | 仅包归位 |
| `app/backend/src/main/java/com/jiyu/media/infrastructure/MediaConfiguration.java` | `app/backend/src/main/java/com/jiyu/media/config/MediaConfiguration.java` | 仅包归位 |
| `app/backend/src/main/java/com/jiyu/media/infrastructure/MediaProperties.java` | `app/backend/src/main/java/com/jiyu/media/config/MediaProperties.java` | 仅包归位 |

### 14.3 引用更新清单

仅更新包声明/import：`app/backend/src/main/java/com/jiyu/ai/application/AiService.java`、`app/backend/src/main/java/com/jiyu/ai/infrastructure/redis/RedisAiQuotaStore.java`、`app/backend/src/main/java/com/jiyu/auth/application/AuthService.java`、`app/backend/src/main/java/com/jiyu/auth/application/VerificationCodeService.java`、`app/backend/src/main/java/com/jiyu/auth/infrastructure/storage/RedisRefreshTokenStore.java`、`app/backend/src/main/java/com/jiyu/auth/infrastructure/storage/RedisVerificationCodeStore.java`、`app/backend/src/main/java/com/jiyu/media/application/MediaService.java`、`app/backend/src/main/java/com/jiyu/media/infrastructure/storage/LocalMediaStorage.java`、`app/backend/src/test/java/com/jiyu/auth/AdminAccountInitializerTest.java`。生产/测试源码中已无 R1 旧 FQCN 引用。

### 14.4 验证命令与结果

| 命令（工作目录 `app/backend`） | 结果 |
|---|---|
| `mvn -q -Dtest=JwtTokenProviderTest,GlobalExceptionHandlerTest,AdminAccountInitializerTest,AiConfigurationGuardTest test` | exit 0；四个 R1 指定测试类通过；上下文加载和 Flyway 25/25 成功 |
| `mvn -q verify` | exit 0；22 份 Surefire 报告，113 tests、0 failures、0 errors、0 skipped；连接 `jdbc:postgresql://localhost:5432/jiyu_test` |
| 静态旧 FQCN 扫描 `rg`（`app/backend/src/main`、`src/test`） | 无 `common.infrastructure.redis`、旧配置类 FQCN 残留 |
| `git diff --find-renames --check` | 通过；未提交、未推送 |

日志中的 PostgreSQL 18.6 高于 Flyway 已测试上限 17、Mockito 动态 agent 警告、预期的异常处理和媒体目录残留测试均沿用既有环境事实，不构成本轮失败。测试使用 `test` profile 的内存替身和 `jiyu_test`，未连接生产 Redis 或主库，未执行 reset SQL。

### 14.5 停止点与保留项

1. R1 仅完成公共 Redis 门面与配置类型归位；不提前执行 R2，不迁移 product 或其他业务模块。
2. 不修改业务逻辑、JWT、安全策略、属性名/默认值、SQL、数据库结构、前端内容或审核结论。
3. 当前两份审核文档的未提交更新保持原样；本节只追加到执行记录，等待 Claude 审核。
4. 不自动 commit 或 push；工作区中的 `http-client.env.json`、`tmp/`、设计/知识库资产和其他无关未跟踪文件继续保留。
