import { useEffect } from "react";
import { Route, Routes, useLocation, useNavigationType } from "react-router-dom";
import Header from "./components/Header.jsx";
import GuestOnly from "./components/GuestOnly.jsx";
import SignedInOnly from "./components/SignedInOnly.jsx";
import CreateItem from "./pages/CreateItem.jsx";
import EditItem from "./pages/EditItem.jsx";
import Home from "./pages/Home.jsx";
import ItemDetails from "./pages/ItemDetails.jsx";
import Login from "./pages/Login.jsx";
import MyClaims from "./pages/MyClaims.jsx";
import MyPosts from "./pages/MyPosts.jsx";
import Register from "./pages/Register.jsx";
import NotFound from "./pages/NotFound.jsx";

export default function App() {
  const { pathname } = useLocation();
  const navigationType = useNavigationType();

  // A new page starts at the top. The Back button keeps its old position
  useEffect(() => {
    if (navigationType !== "POP") window.scrollTo(0, 0);
  }, [pathname, navigationType]);

  return (
    <div className="flex min-h-dvh flex-col">
      <Header />
      <main className="mx-auto w-full max-w-5xl flex-1 px-4 py-8 sm:px-6 sm:py-12">
        <Routes>
          <Route path="/" element={<Home />} />
          <Route path="/items/:id" element={<ItemDetails />} />
          <Route element={<GuestOnly />}>
            <Route path="/login" element={<Login />} />
            <Route path="/register" element={<Register />} />
          </Route>
          <Route element={<SignedInOnly />}>
            <Route path="/items/new" element={<CreateItem />} />
            <Route path="/items/:id/edit" element={<EditItem />} />
            <Route path="/my-posts" element={<MyPosts />} />
            <Route path="/my-claims" element={<MyClaims />} />
          </Route>
          <Route path="*" element={<NotFound />} />
        </Routes>
      </main>
    </div>
  );
}
