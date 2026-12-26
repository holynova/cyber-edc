# 赛博 EDC 局域网分发

手机和 Mac 连接同一可信 Wi-Fi。在 Mac 上运行下方命令打开当前 IP 的页面，用手机扫码。下文以 en1 为例，请替换为实际接口。

```sh
open "http://$(/usr/sbin/ipconfig getifaddr en1):8787/"
```

服务以当前用户的 LaunchAgent 运行。登录后自动启动，Mac 睡眠、关机或退出登录时无法下载。绑定安装时指定的接口与私有网段，仅接受该网段的 IPv4 连接，不修改防火墙，不使用公网隧道。同网段内能连到这台 Mac 的设备都可通过 HTTP 匿名下载。限制基于子网，不识别 Wi-Fi 名称。在其他使用相同网段的网络上也可能可访问。连接不可信网络前可先停止服务。

每次请求按文件名中的三段数字选择最高版本。新安装包必须命名为 CyberEDC-X.Y.Z.apk。建议先验签再在 dist 内原子改名。下载页和下载地址都禁用缓存。服务检查 ZIP 完整性和 Android 基础文件，不校验签名。页面仅提供最新 APK、页面图像和二维码。没有文件上传或目录浏览。地址变化后刷新下载页，重新扫码。

## 安装和维护

在项目根目录执行。需要 macOS、Python 3.10+ 和 uv。安装脚本将二维码依赖放进用户的 Application Support，LaunchAgent 直接引用此项目脚本。移动项目或更换 Python 路径后重新安装。网段改变时按实际情况传入新的接口和私有子网。

```sh
scripts/lan/install.sh en1 192.168.1.0/24
launchctl print "gui/$(id -u)/cc.xiaosang.edc.download"
tail -n 15 ~/Library/Logs/cc.xiaosang.edc.download.log
PYTHONPATH="$HOME/Library/Application Support/cc.xiaosang.edc.download/vendor" python3 scripts/lan/test_server.py
```

临时停止到下次登录，或重新启动已停止的服务，分别执行以下命令之一。

```sh
launchctl bootout "gui/$(id -u)/cc.xiaosang.edc.download"
launchctl bootstrap "gui/$(id -u)" "$HOME/Library/LaunchAgents/cc.xiaosang.edc.download.plist"
```

如需取消自动启动，停止后将对应 plist 移出 LaunchAgents 目录即可。关闭下载页不会停止服务。

## 验证和复建

2026-12-26 在本机测试了主机名和 IP 两条路径，下载文件与本地 v0.5.0 逐字节一致。重启后请求成功。二维码经 ZXing 解码指向当时的局域网 IP。四组测试覆盖版本排序与自动更新、只读访问、异常包、二维码和页面资源。仍需在真实手机网络上确认可达性。

```sh
base="http://$(/usr/sbin/ipconfig getifaddr en1):8787"
mkdir -p .audit dist
curl --noproxy '*' -fsS "$base/qr.png" -o dist/CyberEDC-LAN.png
curl --noproxy '*' -fsS "$base/latest.apk" -o .audit/lan.apk
cmp .audit/lan.apk dist/CyberEDC-0.5.0.apk
```

.audit/lan*.apk 是比对副本，可按上面的 curl 命令重建。.audit/lan-env 是独立试验环境，可通过 uv venv .audit/lan-env 和 uv pip install --python .audit/lan-env/bin/python segno==1.6.6 重建。常驻服务不依赖这些临时文件。保留 dist 中的安装包、项目脚本和 Application Support 中的 vendor。
