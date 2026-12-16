import { Link, useLocation } from "react-router-dom";
import AccountForm from "../components/AccountForm.jsx";
import Field from "../components/Field.jsx";
import { useAuth } from "../lib/AuthProvider.jsx";
import { useForm } from "../lib/useForm.js";

export default function Register() {
  const { register } = useAuth();
  const { state } = useLocation();
  const form = useForm({ fullName: "", email: "", contactNumber: "", password: "" }, register);

  return (
    <AccountForm
      title="Create your account"
      form={form}
      button="Register"
      footer={
        <>
          Already registered?{" "}
          <Link to="/login" state={state} className="font-semibold text-ink underline">
            Log in
          </Link>
        </>
      }
    >
      <Field label="Full name" autoComplete="name" maxLength={100} {...form.field("fullName")} />
      <Field label="Email" type="email" autoComplete="email" maxLength={190} {...form.field("email")} />
      <Field
        label="Contact number"
        type="tel"
        autoComplete="tel"
        maxLength={20}
        hint="This and your name and email are shared only with the other person after a claim is approved."
        {...form.field("contactNumber")}
      />
      <Field
        label="Password"
        type="password"
        autoComplete="new-password"
        minLength={8}
        hint="At least 8 characters."
        {...form.field("password")}
      />
    </AccountForm>
  );
}
