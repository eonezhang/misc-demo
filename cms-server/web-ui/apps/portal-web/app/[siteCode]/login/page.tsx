import { AuthShell } from "@/components/auth/AuthShell";
import { LoginForm } from "@/components/auth/LoginForm";

export default function LoginPage() {
  return (
    <AuthShell
      eyebrow="Welcome back"
      title="欢迎回来。"
      accentTitle="继续你的阅读。"
      description="登录后可收藏文章、关注栏目，并在下次访问时快速找到上次读到的位置。"
      benefits={["个人收藏", "阅读进度", "栏目关注"]}
    >
      <LoginForm />
    </AuthShell>
  );
}
