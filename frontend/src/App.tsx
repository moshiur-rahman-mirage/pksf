
import { useEffect } from 'react'
import client from '@/api/client'
import { tokenStore } from './auth/tokenStore'


function App() {
  useEffect(() => {
    client.get('/actuator/health')
      .then(response => {
        console.log(response.data.status)
      })
      .catch(error => {
        console.error('Health check failed:', error)
      })
  }, [])


  useEffect(() => {
    Object.assign(window, { __t: tokenStore })
  }, [])

  return <h1>PLST</h1>
}

export default App
