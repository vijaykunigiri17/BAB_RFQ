import { Routes, Route, Navigate, Link, useNavigate } from 'react-router-dom';
import { useAuth } from './auth/AuthContext.jsx';
import RequireAuth from './auth/RequireAuth.jsx';
import Login from './auth/Login.jsx';
import Register from './auth/Register.jsx';
import RfqList from './rfq/RfqList.jsx';
import RfqCreate from './rfq/RfqCreate.jsx';
import AuctionDetails from './auction/AuctionDetails.jsx';

function Nav() {
  const { user, logout } = useAuth();
  const navigate = useNavigate();
  if (!user) return null;
  return (
    <div className="nav">
      <Link to="/auctions"><strong>BAB</strong> RFQ</Link>
      <Link to="/auctions">Auctions</Link>
      {user.role === 'BUYER' && <Link to="/rfqs/new">+ New RFQ</Link>}
      <span className="spacer" />
      <span>{user.name}</span>
      <span className="role-badge">{user.role}</span>
      <button onClick={() => { logout(); navigate('/login'); }}>Logout</button>
    </div>
  );
}

export default function App() {
  return (
    <>
      <Nav />
      <Routes>
        <Route path="/login" element={<Login />} />
        <Route path="/register" element={<Register />} />
        <Route path="/auctions" element={<RequireAuth><RfqList /></RequireAuth>} />
        <Route path="/auctions/:id" element={<RequireAuth><AuctionDetails /></RequireAuth>} />
        <Route path="/rfqs/new" element={<RequireAuth roles={['BUYER']}><RfqCreate /></RequireAuth>} />
        <Route path="*" element={<Navigate to="/auctions" replace />} />
      </Routes>
    </>
  );
}
