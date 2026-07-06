# 智能客服系统
访问记录地址：
1、域名访问：http://wenda.giagon.com/
2、ip访问：http://8.134.38.254/login
3、数据库连接地址：8.134.38.254:3306   root  123456（后面会重新部署修改密码）
4、后端服务的地址：8.134.38.254:8080
5、短信平台地址：https://dysms.console.aliyun.com/quickstart?spm=5176.25163407.overview-index-9c3d4_4cfbe_0.17.51a72ec87RWnet
6、企业查询地址：https://market.aliyun.com/detail/cmapi00066849?spm=5176.29867242_210807074.0.0.6ca93e7eefZX1i#sku=yuncode6084900001
7、服务器地址：8.134.38.254 root   GaoA30A96@
8、发送邮箱的地址：mail.sina.net  trans1@giagon.com    Gb93851134@
9、微信公众平台：AppID：wx03d066214c2b62fe       AppSecret：51b60ea346c8f0413dbdf417435e3451
10、官网  https://www.bokela.com/




docker run -d \
--name project-consulation \
--network host \
-e SPRING_DATASOURCE_URL='jdbc:mysql://127.0.0.1:3306/consulation?allowPublicKeyRetrieval=true&useSSL=false&characterEncoding=utf8&connectTimeout=5000&serverTimezone=Asia/Shanghai' \
-e SPRING_DATASOURCE_USERNAME='root' \
-e SPRING_DATASOURCE_PASSWORD='123456' \
project-consulation:latest