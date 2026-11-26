import { AuthShell } from "@/components/auth/AuthShell";
import { RegisterForm } from "@/components/auth/RegisterForm";

export default function RegisterPage() {
  return (
    <AuthShell
      eyebrow="Join 知间"
      title="从今天起，"
      accentTitle="读得更合心意。"
      description="创建账号，收藏你喜欢的文章，关注感兴趣的栏目，让每一次浏览都有迹可循。"
      benefits={["专属收藏夹", "个性化推荐", "持续阅读"]}
    >
      <RegisterForm />
    </AuthShell>
  );
}
