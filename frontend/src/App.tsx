

import './App.css'
import { testMessage } from '@/lib/test'
function App() {
  console.log(import.meta.env.VITE_API_URL)
  console.log(testMessage)
  return (
    <>
    PLST
    </>
  )
}

export default App
