using System;
using System.Collections.Concurrent;
using System.IO;
using System.Net.Sockets;
using System.Text;
using System.Threading;
using UnityEngine;

namespace Game1
{
	public class Session_ME : ISession
	{
		private const int MAX_PACKET_SIZE = 1024 * 1024;
		private const int CONNECT_TIMEOUT_MS = 10000;
		private const int READ_TIMEOUT_MS = 120000;
		private const int WRITE_TIMEOUT_MS = 30000;

		public class Sender
		{
			public ConcurrentQueue<Message> sendingMessage;

			public Sender()
			{
				sendingMessage = new ConcurrentQueue<Message>();
			}

			public void AddMessage(Message message)
			{
				if (message != null)
				{
					sendingMessage.Enqueue(message);
				}
			}

			public void Clear()
			{
				while (sendingMessage.TryDequeue(out _))
				{
				}
			}

			public void run(CancellationToken token)
			{
				while (connected && !token.IsCancellationRequested)
				{
					try
					{
						if (getKeyComplete)
						{
							while (connected && !token.IsCancellationRequested && sendingMessage.TryDequeue(out Message msg))
							{
								doSendMessage(msg);
							}
						}
						token.WaitHandle.WaitOne(5);
					}
					catch (Exception ex)
					{
						Debug.LogWarning("[Session_ME] Sender error: " + ex.Message);
					}
				}
			}
		}

		private class MessageCollector
		{
			public void run(CancellationToken token)
			{
				try
				{
					while (connected && !token.IsCancellationRequested)
					{
						Message message = readMessage();
						if (message == null)
						{
							break;
						}
						try
						{
							if (message.command == -27)
							{
								getKey(message);
							}
							else
							{
								onRecieveMsg(message);
							}
						}
						catch (Exception ex)
						{
							Debug.LogWarning("[Session_ME] Message dispatch error: " + ex.Message);
						}
					}
				}
				catch (Exception ex3)
				{
					if (!token.IsCancellationRequested)
					{
						Debug.LogWarning("[Session_ME] Collector stopped: " + ex3.Message);
					}
				}
				if (!connected || token.IsCancellationRequested)
				{
					return;
				}
				bool mainFlag = isMainSession;
				int elapsed = currentTimeMillis() - timeConnected;
				cleanNetwork();
				if (messageHandler != null)
				{
					EnqueueMainThread(() =>
					{
						if (messageHandler == null)
						{
							return;
						}
						if (elapsed > 500)
						{
							messageHandler.onDisconnected(mainFlag);
						}
						else
						{
							messageHandler.onConnectionFail(mainFlag);
						}
					});
				}
			}

			private void getKey(Message message)
			{
				try
				{
					sbyte b = message.reader().readSByte();
					if (b <= 0)
					{
						Debug.LogError("[Session_ME] Invalid key length: " + b);
						return;
					}
					key = new sbyte[b];
					for (int i = 0; i < b; i++)
					{
						key[i] = message.reader().readSByte();
					}
					for (int j = 0; j < key.Length - 1; j++)
					{
						key[j + 1] ^= key[j];
					}
					getKeyComplete = true;
					if (message.reader().available() > 0)
					{
						GameMidlet.IP2 = message.reader().readUTF();
						GameMidlet.PORT2 = message.reader().readInt();
						GameMidlet.isConnect2 = message.reader().readByte() != 0;
						if (isMainSession && GameMidlet.isConnect2)
						{
							EnqueueMainThread(GameCanvas.connect2);
						}
					}
				}
				catch (Exception ex)
				{
					Debug.LogError("[Session_ME] getKey error: " + ex);
				}
			}

			private static byte[] ReadExactBytes(BinaryReader reader, int count)
			{
				byte[] buffer = new byte[count];
				int offset = 0;
				while (offset < count)
				{
					int read = reader.Read(buffer, offset, count - offset);
					if (read <= 0)
					{
						throw new EndOfStreamException("Unexpected EOF while reading packet body");
					}
					offset += read;
				}
				return buffer;
			}

			private Message readMessage2(sbyte cmd)
			{
				int num = readKey(dis.ReadSByte()) + 128;
				int num2 = readKey(dis.ReadSByte()) + 128;
				int num3 = ((readKey(dis.ReadSByte()) + 128) * 256 + num2) * 256 + num;
				if (num3 < 0 || num3 > MAX_PACKET_SIZE)
				{
					throw new InvalidDataException("[Session_ME] Packet size out of bounds: " + num3);
				}
				if (cmd == -28)
				{
					Debug.Log("data - length" + num3);
				}
				sbyte[] array = new sbyte[num3];
				if (num3 > 0)
				{
					byte[] raw = ReadExactBytes(dis, num3);
					Buffer.BlockCopy(raw, 0, array, 0, num3);
				}
				recvByteCount += 5 + num3;
				int num4 = recvByteCount + sendByteCount;
				strRecvByteCount = num4 / 1024 + "." + num4 % 1024 / 102 + "Kb";
				if (getKeyComplete)
				{
					for (int i = 0; i < array.Length; i++)
					{
						array[i] = readKey(array[i]);
					}
				}
				return new Message(cmd, array);
			}

			private Message readMessage()
			{
				try
				{
					sbyte b = dis.ReadSByte();
					if (getKeyComplete)
					{
						b = readKey(b);
					}
					if (b == -32 || b == -66 || b == 11 || b == -67 || b == -74 || b == -87 || b == 66 || b == 12)
					{
						return readMessage2(b);
					}
					int num;
					if (getKeyComplete)
					{
						sbyte b2 = dis.ReadSByte();
						sbyte b3 = dis.ReadSByte();
						num = ((readKey(b2) & 0xFF) << 8) | (readKey(b3) & 0xFF);
					}
					else
					{
						sbyte num2 = dis.ReadSByte();
						sbyte b4 = dis.ReadSByte();
						num = ((num2 & 0xFF) << 8) | (b4 & 0xFF);
					}
					if (num < 0 || num > MAX_PACKET_SIZE)
					{
						throw new InvalidDataException("[Session_ME] Packet size out of bounds: " + num);
					}
					sbyte[] array = new sbyte[num];
					if (num > 0)
					{
						byte[] raw = ReadExactBytes(dis, num);
						Buffer.BlockCopy(raw, 0, array, 0, num);
					}
					recvByteCount += 5 + num;
					int num3 = recvByteCount + sendByteCount;
					strRecvByteCount = num3 / 1024 + "." + num3 % 1024 / 102 + "Kb";
					if (getKeyComplete)
					{
						for (int i = 0; i < array.Length; i++)
						{
							array[i] = readKey(array[i]);
						}
					}
					return new Message(b, array);
				}
				catch (EndOfStreamException)
				{
					return null;
				}
				catch (IOException ex)
				{
					CancellationTokenSource sessionCts = cts;
					if (connected && (sessionCts == null || !sessionCts.IsCancellationRequested))
					{
						Debug.LogWarning("[Session_ME] IO error in readMessage: " + ex.Message);
					}
					return null;
				}
				catch (Exception ex)
				{
					Debug.LogError("[Session_ME] readMessage error: " + ex);
					return null;
				}
			}
		}

		protected static Session_ME instance = new Session_ME();

		private static NetworkStream dataStream;

		private static BinaryReader dis;

		private static BinaryWriter dos;

		private static readonly object sendLock = new object();

		private static readonly object lifecycleLock = new object();

		private static CancellationTokenSource cts;

		public static IMessageHandler messageHandler;

		public static bool isMainSession = true;

		private static TcpClient sc;

		public static volatile bool connected;

		public static volatile bool connecting;

		private static Sender sender = new Sender();

		public static Thread initThread;

		public static Thread collectorThread;

		public static Thread sendThread;

		public static int sendByteCount;

		public static int recvByteCount;

		private static volatile bool getKeyComplete;

		public static sbyte[] key = null;

		private static int curR;

		private static int curW;

		private static int timeConnected;

		public static string strRecvByteCount = string.Empty;

		public static bool isCancel;

		private string host;

		private int port;

		private long timeWaitConnect;

		public static int count;

		public static readonly ConcurrentQueue<Message> recieveMsg = new ConcurrentQueue<Message>();

		private static readonly ConcurrentQueue<Action> mainThreadActions = new ConcurrentQueue<Action>();

		private static void EnqueueMainThread(Action action)
		{
			if (action != null)
			{
				mainThreadActions.Enqueue(action);
			}
		}

		public void clearSendingMessage()
		{
			sender.Clear();
		}

		public static Session_ME gI()
		{
			if (instance == null)
			{
				instance = new Session_ME();
			}
			return instance;
		}

		public bool isConnected()
		{
			if (connected && sc != null)
			{
				return dis != null;
			}
			return false;
		}

		public void setHandler(IMessageHandler msgHandler)
		{
			messageHandler = msgHandler;
		}

		public void connect(string host, int port)
		{
			if (!connected && !connecting && mSystem.currentTimeMillis() >= timeWaitConnect)
			{
				timeWaitConnect = mSystem.currentTimeMillis() + 50;
				if (isMainSession)
				{
					ServerListScreen.testConnect = -1;
				}
				this.host = host;
				this.port = port;
				getKeyComplete = false;
				close();
				Debug.Log("host: " + host + ":" + port);
				initThread = new Thread(NetworkInit)
				{
					IsBackground = true
				};
				initThread.Start();
			}
		}

		private void NetworkInit()
		{
			isCancel = false;
			connecting = true;
			connected = false;
			try
			{
				doConnect(host, port);
				bool mainFlag = isMainSession;
				EnqueueMainThread(() =>
				{
					if (messageHandler != null)
					{
						messageHandler.onConnectOK(mainFlag);
					}
				});
			}
			catch (Exception ex)
			{
				Debug.LogWarning("[Session_ME] Connect failed: " + ex.Message);
				close();
				bool mainFlag = isMainSession;
				EnqueueMainThread(() =>
				{
					if (messageHandler != null)
					{
						messageHandler.onConnectionFail(mainFlag);
					}
				});
			}
		}

		public void doConnect(string host, int port)
		{
			TcpClient client = new TcpClient();
			client.NoDelay = true;
			client.ReceiveTimeout = READ_TIMEOUT_MS;
			client.SendTimeout = WRITE_TIMEOUT_MS;
			IAsyncResult ar = client.BeginConnect(host, port, null, null);
			if (!ar.AsyncWaitHandle.WaitOne(CONNECT_TIMEOUT_MS, false))
			{
				client.Close();
				throw new TimeoutException("Connection timed out after " + CONNECT_TIMEOUT_MS + "ms");
			}
			client.EndConnect(ar);

			CancellationTokenSource newCts = new CancellationTokenSource();
			lock (lifecycleLock)
			{
				cts = newCts;
				sc = client;
				dataStream = sc.GetStream();
				dis = new BinaryReader(dataStream, new UTF8Encoding());
				dos = new BinaryWriter(dataStream, new UTF8Encoding());
				connected = true;
				connecting = false;
				timeConnected = currentTimeMillis();
				key = null;
			}

			CancellationToken token = newCts.Token;
			sendThread = new Thread(() => sender.run(token)) { IsBackground = true };
			sendThread.Start();
			collectorThread = new Thread(() => new MessageCollector().run(token)) { IsBackground = true };
			collectorThread.Start();
			doSendMessage(new Message(-27));
		}

		public void sendMessage(Message message)
		{
			count++;
			Res.outz("SEND MSG: " + message.command);
			sender.AddMessage(message);
		}

		private static void doSendMessage(Message m)
		{
			if (m == null)
			{
				return;
			}
			sbyte[] data = m.getData();
			lock (sendLock)
			{
				BinaryWriter writer = dos;
				if (writer == null)
				{
					return;
				}
				try
				{
					int dataLen = data != null ? data.Length : 0;
					byte[] packet = new byte[3 + dataLen];
					int offset = 0;

					if (getKeyComplete)
					{
						packet[offset++] = (byte)writeKey(m.command);
					}
					else
					{
						packet[offset++] = (byte)m.command;
					}

					if (data != null)
					{
						if (getKeyComplete)
						{
							packet[offset++] = (byte)writeKey((sbyte)(dataLen >> 8));
							packet[offset++] = (byte)writeKey((sbyte)(dataLen & 0xFF));
						}
						else
						{
							packet[offset++] = (byte)(dataLen & 0xFF);
							packet[offset++] = (byte)((dataLen >> 8) & 0xFF);
						}
						if (getKeyComplete)
						{
							for (int i = 0; i < dataLen; i++)
							{
								packet[offset++] = (byte)writeKey(data[i]);
							}
						}
						else
						{
							Buffer.BlockCopy(data, 0, packet, offset, dataLen);
						}
						sendByteCount += 5 + dataLen;
					}
					else
					{
						if (getKeyComplete)
						{
							packet[offset++] = (byte)writeKey(0);
							packet[offset++] = (byte)writeKey(0);
						}
						else
						{
							packet[offset++] = 0;
							packet[offset++] = 0;
						}
						sendByteCount += 5;
					}

					writer.Write(packet, 0, packet.Length);
					writer.Flush();
				}
				catch (Exception ex)
				{
					Debug.LogWarning("[Session_ME] doSendMessage error: " + ex.Message);
				}
			}
		}

		public static sbyte readKey(sbyte b)
		{
			sbyte result = (sbyte)((key[curR++] & 0xFF) ^ (b & 0xFF));
			if (curR >= key.Length)
			{
				curR %= key.Length;
			}
			return result;
		}

		public static sbyte writeKey(sbyte b)
		{
			sbyte result = (sbyte)((key[curW++] & 0xFF) ^ (b & 0xFF));
			if (curW >= key.Length)
			{
				curW %= key.Length;
			}
			return result;
		}

		public static void onRecieveMsg(Message msg)
		{
			if (Thread.CurrentThread.Name == Main.mainThreadName)
			{
				messageHandler.onMessage(msg);
			}
			else if (msg != null)
			{
				recieveMsg.Enqueue(msg);
			}
		}

		public static void update()
		{
			while (mainThreadActions.TryDequeue(out Action action))
			{
				try
				{
					action();
				}
				catch (Exception ex)
				{
					Debug.LogException(ex);
				}
			}

			while (!Controller.isStopReadMessage && recieveMsg.TryDequeue(out Message message))
			{
				if (message == null)
				{
					continue;
				}
				try
				{
					if (messageHandler != null)
					{
						messageHandler.onMessage(message);
					}
				}
				catch (Exception ex)
				{
					Debug.LogException(ex);
				}
			}
		}

		public void close()
		{
			cleanNetwork();
		}

		private static void cleanNetwork()
		{
			lock (lifecycleLock)
			{
				connected = false;
				connecting = false;
				getKeyComplete = false;
				key = null;
				curR = 0;
				curW = 0;

				if (cts != null)
				{
					try
					{
						cts.Cancel();
						cts.Dispose();
					}
					catch (Exception ex)
					{
						Debug.LogWarning("[Session_ME] Error cancelling CTS: " + ex.Message);
					}
					cts = null;
				}

				CloseQuietly(dis);
				dis = null;
				CloseQuietly(dos);
				dos = null;
				CloseQuietly(dataStream);
				dataStream = null;
				if (sc != null)
				{
					try
					{
						sc.Close();
					}
					catch (Exception ex)
					{
						Debug.LogWarning("[Session_ME] Error closing TcpClient: " + ex.Message);
					}
					sc = null;
				}

				sendThread = null;
				initThread = null;
				collectorThread = null;
				sender.Clear();
				if (isMainSession)
				{
					ServerListScreen.testConnect = 0;
				}
			}
		}

		private static void CloseQuietly(IDisposable disposable)
		{
			if (disposable == null)
			{
				return;
			}
			try
			{
				disposable.Dispose();
			}
			catch (Exception ex)
			{
				Debug.LogWarning("[Session_ME] Error disposing stream: " + ex.Message);
			}
		}

		public static int currentTimeMillis()
		{
			return Environment.TickCount;
		}

		public bool isCompareIPConnect()
		{
			return true;
		}
	}
}
