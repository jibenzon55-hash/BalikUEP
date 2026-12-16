import { Link } from "react-router-dom";
import AccountForm from "../components/AccountForm.jsx";
import Field from "../components/Field.jsx";
import { useAuth } from "../lib/AuthProvider.jsx";
import { useForm } from "../lib/useForm.js";

export default function Login() {
  const { logIn } = useAuth();
  const form = useForm({ email: "", password: "" }, logIn);

  return (
    <AccountForm
      title="Log in"
      form={form}
      button="Log in"
      footer={
        <>
          No account yet?{" "}
          <Link to="/register" className="font-semibold text-ink underline">
            Register
          </Link>
        </>
      }
    >
      <Field label="Email" type="email" autoComplete="email" {...form.field("email")} />
      <Field label="Password" type="password" autoComplete="current-password" {...form.field("password")} />
    </AccountForm>
  );
}
