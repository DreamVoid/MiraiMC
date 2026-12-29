package me.dreamvoid.miraimc.internal;

import kotlin.coroutines.Continuation;
import kotlin.coroutines.CoroutineContext;
import kotlinx.coroutines.Dispatchers;
import me.dreamvoid.miraimc.api.MiraiMC;
import net.mamoe.mirai.Bot;
import net.mamoe.mirai.auth.QRCodeLoginListener;
import net.mamoe.mirai.network.CustomLoginFailedException;
import net.mamoe.mirai.utils.DeviceVerificationRequests;
import net.mamoe.mirai.utils.DeviceVerificationResult;
import net.mamoe.mirai.utils.LoginSolver;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.File;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Files;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.NoSuchElementException;
import java.util.concurrent.ConcurrentHashMap;

import static java.text.MessageFormat.format;

public class MiraiLoginSolver extends LoginSolver {
    private static final ConcurrentHashMap<Bot, VerificationSession> sessions = new ConcurrentHashMap<>();

    private final CustomLoginFailedException loginCancelException = new CustomLoginFailedException(true, "用户终止登录") {
    };

    private static VerificationSession getOrCreateSession(Bot bot) {
        return sessions.computeIfAbsent(bot, b -> new VerificationSession());
    }

    private static VerificationSession beginSession(Bot bot) {
        return sessions.compute(bot, (b, existing) -> existing == null || existing.isCancelled() ? new VerificationSession() : existing);
    }

    private static void removeSession(Bot bot, VerificationSession session) {
        sessions.remove(bot, session);
    }

    private static final class VerificationSession {
        private final Object monitor = new Object();
        private final Deque<String> inputs = new ArrayDeque<>();
        private boolean cancelled;

        void submit(String input) {
            if (input == null) return;
            synchronized (monitor) {
                if (cancelled) return;
                inputs.addLast(input);
                monitor.notifyAll();
            }
        }

        void cancel() {
            synchronized (monitor) {
                cancelled = true;
                inputs.clear();
                monitor.notifyAll();
            }
        }

        String await() throws InterruptedException {
            synchronized (monitor) {
                while (!cancelled && inputs.isEmpty()) {
                    monitor.wait();
                }
                if (cancelled) return "cancel";
                return inputs.removeFirst();
            }
        }

        boolean isCancelled() {
            synchronized (monitor) {
                return cancelled;
            }
        }
    }

    /**
     * 图片验证码
     *
     * @param bot          机器人实例
     * @param imageData    图片内容
     * @param continuation (?)
     * @return 验证码结果
     */
    @Nullable
    @Override
    public String onSolvePicCaptcha(@NotNull Bot bot, byte[] imageData, @NotNull Continuation<? super String> continuation) {
        VerificationSession session = beginSession(bot);

        // 建立机器人账号文件夹
        File ImageDir = new File(MiraiMC.getConfig().PluginDir, "verify-image");
        Utils.secureDirectory(ImageDir.toPath());

        // 验证码保存到本地
        File imageFile = new File(ImageDir, format("{0}-verify.png", String.valueOf(bot.getId())));
        try (OutputStream fos = Files.newOutputStream(imageFile.toPath())) {
            fos.write(imageData);
            fos.flush();
        } catch (IOException e) {
            bot.getLogger().warning(format("保存验证码图片文件时出现异常，原因: {0}", e));
        }
        Utils.secureFile(imageFile.toPath());

        try {
            bot.getLogger().warning(format("当前登录的QQ（{0}）需要文字验证码验证", String.valueOf(bot.getId())));
            bot.getLogger().warning("请找到下面的文件并识别文字验证码");
            bot.getLogger().warning(imageFile.getPath());
            bot.getLogger().warning(format("识别完成后，请输入指令 /miraiverify captcha {0} <验证码>", String.valueOf(bot.getId())));
            bot.getLogger().warning(format("如需取消登录，请输入指令 /miraiverify cancel {0}", String.valueOf(bot.getId())));
            bot.getLogger().warning("如需帮助，请参阅: https://docs.miraimc.dreamvoid.me/troubleshoot/verify-guide#word-captcha");
            String result = session.await();
            if (!"cancel".equals(result)) {
                return result;
            }
            throw loginCancelException;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw loginCancelException;
        } finally {
            removeSession(bot, session);
        }
    }

    /**
     * 滑块验证码
     *
     * @param bot          机器人实例
     * @param verifyUrl    滑动验证码验证链接
     * @param continuation (?)
     * @return 验证码解决成功后获得的 ticket
     */
    @Nullable
    @Override
    public String onSolveSliderCaptcha(@NotNull Bot bot, @NotNull String verifyUrl, @NotNull Continuation<? super String> continuation) {
        VerificationSession session = beginSession(bot);
        try {
            bot.getLogger().warning(format("当前登录的QQ（{0}）需要滑动验证码验证", String.valueOf(bot.getId())));
            bot.getLogger().warning("请打开以下链接进行验证");
            bot.getLogger().warning(verifyUrl);
            bot.getLogger().warning(format("验证完成后，请输入指令 /miraiverify captcha {0} <ticket>", String.valueOf(bot.getId())));
            bot.getLogger().warning(format("如需取消登录，请输入指令 /miraiverify cancel {0}", String.valueOf(bot.getId())));
            bot.getLogger().warning("如需帮助，请参阅: https://docs.miraimc.dreamvoid.me/troubleshoot/verify-guide#slide-captcha");
            String result = session.await();
            if (!"cancel".equals(result)) {
                return result;
            }
            throw loginCancelException;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw loginCancelException;
        } finally {
            removeSession(bot, session);
        }
    }

    /**
     * 设备锁
     *
     * @param bot          机器人实例
     * @param verifyUrl    设备锁验证链接
     * @param continuation (?)
     * @return 任意值
     * @see #onSolveDeviceVerification(Bot, DeviceVerificationRequests, Continuation)
     * @since mirai 2.13.3
     * @deprecated
     */
    @Nullable
    @Override
    @Deprecated
    @SuppressWarnings("deprecation")
    public Object onSolveUnsafeDeviceLoginVerify(@NotNull Bot bot, @NotNull String verifyUrl, @NotNull Continuation<? super String> continuation) {
        VerificationSession session = beginSession(bot);
        try {
            bot.getLogger().warning(format("当前登录的QQ（{0}）需要设备锁验证", String.valueOf(bot.getId())));
            bot.getLogger().warning("请打开以下链接进行验证");
            bot.getLogger().warning(verifyUrl);
            bot.getLogger().warning(format("验证完成后，请输入指令 /miraiverify unsafedevice {0}", String.valueOf(bot.getId())));
            bot.getLogger().warning(format("如需取消登录，请输入指令 /miraiverify cancel {0}", String.valueOf(bot.getId())));
            bot.getLogger().warning("如需帮助，请参阅: https://docs.miraimc.dreamvoid.me/troubleshoot/verify-guide#device-locker");
            String result = session.await();
            if (!"cancel".equals(result)) {
                return null;
            }
            throw loginCancelException;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw loginCancelException;
        } finally {
            removeSession(bot, session);
        }
    }

    @Nullable
    @Override
    public Object onSolveDeviceVerification(@NotNull Bot bot, @NotNull DeviceVerificationRequests requests, @NotNull Continuation<? super DeviceVerificationResult> $completion) {
        VerificationSession session = beginSession(bot);
        try {
            bot.getLogger().warning(format("当前登录的QQ（{0}）需要完成设备验证", String.valueOf(bot.getId())));
            bot.getLogger().warning(format("短信验证方式{0}", requests.getSms() != null ? "可用" : "不可用，请勿使用此方式"));
            bot.getLogger().warning(format("其他验证方式{0}", requests.getFallback() != null ? "可用" : "不可用，请勿使用此方式"));
            if (requests.getPreferSms())
                bot.getLogger().warning("服务器要求使用短信验证码验证，但仍可以尝试其他验证方式");
            bot.getLogger().warning(format("如需使用短信验证方式，请输入指令 /miraiverify deviceverify {0} sms", String.valueOf(bot.getId())));
            bot.getLogger().warning(format("如需使用其他验证方式，请输入指令 /miraiverify deviceverify {0} fallback", String.valueOf(bot.getId())));
            bot.getLogger().warning(format("如需取消登录，请输入指令 /miraiverify cancel {0}", String.valueOf(bot.getId())));
            bot.getLogger().warning("如需帮助，请参阅: https://docs.miraimc.dreamvoid.me/troubleshoot/verify-guide#device-verify");

            while (true) {
                String choice = session.await();
                if ("cancel".equalsIgnoreCase(choice)) {
                    throw loginCancelException;
                }
                if ("sms".equalsIgnoreCase(choice)) {
                    if (requests.getSms() == null) {
                        bot.getLogger().warning(format("当前登录的QQ（{0}）不支持使用短信验证方式", String.valueOf(bot.getId())));
                        throw loginCancelException;
                    }
                    requests.getSms().requestSms(new Continuation<>() {
                        @NotNull
                        @Override
                        public CoroutineContext getContext() {
                            return Dispatchers.getIO();
                        }

                        @Override
                        public void resumeWith(@NotNull Object o) {
                        }
                    });
                    bot.getLogger().warning(format("当前登录的QQ（{0}）将使用短信验证码验证", String.valueOf(bot.getId())));
                    bot.getLogger().warning(format("一条包含验证码的短信将会发送到地区代码为{0}、号码为{1}的手机上", requests.getSms().getCountryCode(), requests.getSms().getPhoneNumber()));
                    bot.getLogger().warning(format("收到验证码后，请输入指令 /miraiverify deviceverify {0} <验证码>", String.valueOf(bot.getId())));
                    bot.getLogger().warning(format("如需取消登录，请输入指令 /miraiverify cancel {0}，取消登录后需要等待至少1分钟才能重新登录", String.valueOf(bot.getId())));
                    String code = session.await();
                    if ("cancel".equalsIgnoreCase(code)) {
                        throw loginCancelException;
                    }
                    return requests.getSms().solved(code);
                }
                if ("fallback".equalsIgnoreCase(choice)) {
                    if (requests.getFallback() == null) {
                        bot.getLogger().warning(format("当前登录的QQ（{0}）不支持使用其他验证方式", String.valueOf(bot.getId())));
                        throw loginCancelException;
                    }
                    bot.getLogger().warning(format("当前登录的QQ（{0}）将使用其他验证方式", String.valueOf(bot.getId())));
                    bot.getLogger().warning("请打开以下链接进行验证");
                    bot.getLogger().warning(requests.getFallback().getUrl());
                    bot.getLogger().warning(format("验证完成后，请输入指令 /miraiverify deviceverify {0}", String.valueOf(bot.getId())));
                    bot.getLogger().warning(format("如需取消登录，请输入指令 /miraiverify cancel {0}", String.valueOf(bot.getId())));
                    String confirm = session.await();
                    if ("cancel".equalsIgnoreCase(confirm)) {
                        throw loginCancelException;
                    }
                    return requests.getFallback().solved();
                }
                bot.getLogger().warning(format("未知的验证方式: {0}，请重新输入 sms 或 fallback", choice));
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw loginCancelException;
        } finally {
            removeSession(bot, session);
        }
    }

    @NotNull
    @Override
    public QRCodeLoginListener createQRCodeLoginListener(@NotNull Bot bot) {
        return new QRCodeLoginListener() {
            @Override
            public void onStateChanged(@NotNull Bot bot, @NotNull QRCodeLoginListener.State state) {
                bot.getLogger().info(format("当前登录的QQ（{0}）的二维码状态已更新：{1}", String.valueOf(bot.getId()), state.name()));

                if (state == State.CONFIRMED) {
                    sessions.remove(bot);
                }
            }

            @Override
            public void onFetchQRCode(@NotNull Bot bot, @NotNull byte[] bytes) {
                // 建立扫码文件夹
                File ImageDir = new File(MiraiMC.getConfig().PluginDir, "qrcode-image");
                Utils.secureDirectory(ImageDir.toPath());

                File imageFile = new File(ImageDir, bot.getId() + ".png");

                boolean saveSuccess = false;

                try (OutputStream os = Files.newOutputStream(imageFile.toPath())) {
                    os.write(bytes, 0, bytes.length);
                    os.flush();
                    saveSuccess = true;
                } catch (IOException e) {
                    bot.getLogger().warning(format("保存二维码图片文件时出现异常，原因: {0}", e));
                }
                Utils.secureFile(imageFile.toPath());

                bot.getLogger().warning(format("当前登录的QQ（{0}）的登录二维码已准备好", String.valueOf(bot.getId())));
                bot.getLogger().warning("请找到下面的文件并使用登录当前QQ的客户端识别二维码");
                bot.getLogger().warning(imageFile.getPath());
                bot.getLogger().warning("识别完成后，请在客户端完成验证流程");
                bot.getLogger().warning(format("如需取消登录，请输入指令 /miraiverify cancel {0}，5秒内将会取消登录", String.valueOf(bot.getId())));
                bot.getLogger().warning("如需帮助，请参阅: https://docs.miraimc.dreamvoid.me/troubleshoot/verify-guide#qrcode");

                if (saveSuccess && MiraiMC.getConfig().General_AutoOpenQRCodeFile) {
                    try {
                        Runtime.getRuntime().exec(new String[]{"explorer", imageFile.getPath()});
                        bot.getLogger().info("已尝试使用系统方式直接打开二维码图片");
                    } catch (IOException ignored) {
                        bot.getLogger().warning("打开二维码图片失败，仍然可以找到并手动打开文件");
                    }
                }
            }

            /**
             * 每5秒调用一次，mirai 会等待此方法返回才会检查二维码状态
             */
            @Override
            public void onIntervalLoop() {
                VerificationSession session = sessions.get(bot);
                if (session != null && session.isCancelled()) {
                    sessions.remove(bot, session);
                    throw loginCancelException;
                }
            }
        };
    }

    /**
     * 解决登录验证<br>
     * 此方法只可用于设备锁
     *
     * @param BotAccount 机器人账号
     * @throws NoSuchElementException 机器人不存在时抛出
     * @see #solve(long, String)
     */
    public static void solve(long BotAccount) throws NoSuchElementException {
        Bot bot = Bot.getInstance(BotAccount);
        getOrCreateSession(bot).submit("continue");
    }

    /**
     * 解决登录验证<br>
     * 此方法可用于验证码和设备验证
     *
     * @param BotAccount 机器人账号
     * @param Code       验证内容
     * @throws NoSuchElementException 机器人不存在时抛出
     * @see #solve(long)
     */
    public static void solve(long BotAccount, String Code) throws NoSuchElementException {
        Bot bot = Bot.getInstance(BotAccount);
        getOrCreateSession(bot).submit(Code == null ? "cancel" : Code);
    }

    /**
     * 取消一个机器人的登录验证流程
     *
     * @param BotAccount 机器人账号
     * @throws NoSuchElementException 机器人不存在时抛出
     */
    public static void cancel(long BotAccount) throws NoSuchElementException {
        Bot bot = Bot.getInstance(BotAccount);
        getOrCreateSession(bot).cancel();
    }

    /**
     * 取消所有机器人的登录验证流程
     */
    public static void cancelAll() {
        for (Bot bot : new ArrayList<>(sessions.keySet())) {
            VerificationSession session = sessions.get(bot);
            if (session != null) {
                session.cancel();
            }
        }
    }
}
