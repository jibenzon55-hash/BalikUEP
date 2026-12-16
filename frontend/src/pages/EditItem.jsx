import { useNavigate, useParams } from "react-router-dom";
import ItemForm from "../components/ItemForm.jsx";
import Message from "../components/Message.jsx";
import { api } from "../lib/api.js";
import { useApi } from "../lib/useApi.js";

export default function EditItem() {
  const { id } = useParams();
  const navigate = useNavigate();
  const { data: item, error, loading } = useApi(`/items/${id}`);

  if (loading) return <p className="text-muted">Loading the post…</p>;
  if (error) return <Message>{error.message}</Message>;
  if (!item.mine) return <Message>You can change only your own posts.</Message>;

  async function save(body) {
    await api(`/items/${id}`, { method: "PUT", body });
    navigate(`/items/${id}`, { replace: true });
  }

  return (
    <div className="mx-auto max-w-xl">
      <h1 className="mb-6 text-3xl">Edit your post</h1>
      <ItemForm type={item.type} item={item} button="Save changes" onSave={save} />
    </div>
  );
}
