
import { useEffect } from "react";
import client from "@/api/client";
import { login, decodeJwt } from "@/api/auth";

async function testUsers() {
  try {
    const response = await client.get("/members");
    console.log("Users:", response.data);
  } catch (error: any) {
    console.log("Status:", error.response?.status);
  }
}

function App() {

  useEffect(() => {
    testUsers();
  }, []);

  const handleLogin = async () => {
    try {
      const tokens = await login(
        "pksf_admin@abc.com",
        "Password@123"
      );

      const decoded = decodeJwt(tokens.accessToken);

      console.log("Role:", decoded.role);

      // Test authenticated request after login
      await testUsers();

    } catch (error) {
      console.log("Login failed:", error);
    }
  };

  return (
    <>
      <button onClick={handleLogin}>
        Test Login
      </button>
    </>
  );
}

export default App;
