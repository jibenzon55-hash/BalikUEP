import { useState } from "react";

/** Form values, the loading state, and errors from the server. */
export function useForm(initialValues, onSubmit) {
  const [values, setValues] = useState(initialValues);
  const [error, setError] = useState(null);
  const [sending, setSending] = useState(false);

  async function submit(event) {
    event.preventDefault();
    setSending(true);
    setError(null);
    try {
      await onSubmit(values);
    } catch (problem) {
      setError(problem);
    } finally {
      setSending(false);
    }
  }

  /** The props that a <Field> needs. */
  function field(name) {
    return {
      name,
      value: values[name],
      error: error?.fields?.[name],
      onChange: (event) => setValues({ ...values, [name]: event.target.value }),
    };
  }

  return { field, submit, sending, error };
}
