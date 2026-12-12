import axios from 'axios';

const api = axios.create({
  baseURL: '/api',
  timeout: 180000,
});

export async function fetchDocuments() {
  const { data } = await api.get('/documents');
  return data;
}

export async function uploadDocument(file, onProgress) {
  const formData = new FormData();
  formData.append('file', file);
  const { data } = await api.post('/documents/upload', formData, {
    onUploadProgress: (event) => {
      if (onProgress && event.total) {
        onProgress(Math.round((event.loaded * 100) / event.total));
      }
    },
  });
  return data;
}

export async function deleteDocument(id) {
  await api.delete(`/documents/${id}`);
}

export async function askQuestion(question, documentId) {
  const payload = { question };
  if (documentId) {
    payload.documentId = documentId;
  }
  const { data } = await api.post('/chat/ask', payload);
  return data;
}

export function errorMessage(error) {
  if (error?.response?.data?.message) {
    return error.response.data.message;
  }
  if (error?.code === 'ECONNABORTED') {
    return 'The request took too long. The AI model may still be loading. Please try again.';
  }
  if (!error?.response) {
    return 'Cannot reach the StudyMate backend. Is Spring Boot running on port 8080?';
  }
  return 'Something went wrong. Please try again.';
}
