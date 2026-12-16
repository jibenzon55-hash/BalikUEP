import { useEffect, useRef } from "react";
import Field from "./Field.jsx";
import Message from "./Message.jsx";
import PhotoField from "./PhotoField.jsx";
import { today } from "../lib/format.js";
import { useApi } from "../lib/useApi.js";
import { useForm } from "../lib/useForm.js";

/** The shared form of the Create and Edit pages. "item" is the post to edit, if there is one. */
export default function ItemForm({ type, item, button, onSave }) {
  const { data: categories, error: categoriesError } = useApi("/categories");
  const formElement = useRef(null);
  const form = useForm(
    {
      title: item?.title ?? "",
      description: item?.description ?? "",
      categoryId: item?.categoryId ?? "",
      location: item?.location ?? "",
      date: item?.date ?? "",
      verificationQuestion: item?.verificationQuestion ?? "",
      photo: null,
      removePhoto: false,
    },
    (values) => {
      const body = new FormData();
      body.append("type", type);
      for (const [name, value] of Object.entries(values)) {
        if (value !== null) body.append(name, value);
      }
      return onSave(body);
    },
  );
  const found = type === "FOUND";

  // Take the person to the first field with a problem
  useEffect(() => {
    if (form.error) formElement.current?.querySelector('[aria-invalid="true"]')?.focus();
  }, [form.error]);

  return (
    <form ref={formElement} onSubmit={form.submit} className="space-y-5">
      <Field
        label="What is it?"
        placeholder="Black leather wallet"
        maxLength={120}
        {...form.field("title")}
      />
      <Field label="Category" as="select" {...form.field("categoryId")}>
        <option value="">Choose one</option>
        {categories?.map((category) => (
          <option key={category.id} value={category.id}>
            {category.name}
          </option>
        ))}
      </Field>
      {categoriesError && <Message>{categoriesError.message}</Message>}
      <Field
        label="Description"
        as="textarea"
        rows={4}
        maxLength={2000}
        hint={
          found
            ? "Describe it in general. Leave out one detail that only the owner would know."
            : "Color, brand, size, and anything that makes it easy to recognize."
        }
        {...form.field("description")}
      />
      <Field
        label={found ? "Where did you find it?" : "Where did you last have it?"}
        placeholder="Library entrance"
        maxLength={120}
        {...form.field("location")}
      />
      <Field
        label={found ? "When did you find it?" : "When did you lose it?"}
        type="date"
        max={today()}
        {...form.field("date")}
      />
      <PhotoField
        file={form.values.photo}
        currentUrl={form.values.removePhoto ? null : item?.photoUrl}
        required={found}
        error={form.error?.fields?.photo}
        onChange={(photo) => form.setValue("photo", photo)}
        onRemove={() => form.setValue("removePhoto", true)}
      />
      {found && (
        <Field
          label="Question for the owner"
          placeholder="What sticker is on the back?"
          maxLength={255}
          hint="People answer this when they claim the item. Make sure the photo doesn't give the answer away."
          {...form.field("verificationQuestion")}
        />
      )}
      {form.error && <Message>{form.error.fields?.type ?? form.error.message}</Message>}
      <button className="button-primary w-full sm:w-auto" disabled={form.sending}>
        {form.sending ? "Saving…" : button}
      </button>
    </form>
  );
}
