using System;
using System.Collections.Concurrent;
using System.IO;
using System.Threading;
using UnityEngine;

namespace Game1
{
    public class Rms
    {
        public static int status;

        public static sbyte[] data;

        public static string filename;

        private const int DISPATCH_TIMEOUT_MS = 2500;

        private static readonly ConcurrentQueue<Action> mainThreadQueue = new ConcurrentQueue<Action>();

        public static void saveRMS(string filename, sbyte[] data)
        {
            if (Thread.CurrentThread.Name == Main.mainThreadName)
            {
                __saveRMS(filename, data);
            }
            else
            {
                _saveRMS(filename, data);
            }
        }

        public static sbyte[] loadRMS(string filename)
        {
            if (Thread.CurrentThread.Name == Main.mainThreadName)
            {
                return __loadRMS(filename);
            }
            return _loadRMS(filename);
        }

        public static string loadRMSString(string fileName)
        {
            sbyte[] array = loadRMS(fileName);
            if (array == null)
            {
                return null;
            }
            DataInputStream dataInputStream = new DataInputStream(array);
            try
            {
                string result = dataInputStream.readUTF();
                dataInputStream.close();
                return result;
            }
            catch (Exception ex)
            {
                Cout.println(ex.StackTrace);
            }
            return null;
        }

        public static byte[] convertSbyteToByte(sbyte[] var)
        {
            byte[] array = new byte[var.Length];
            for (int i = 0; i < var.Length; i++)
            {
                if (var[i] > 0)
                {
                    array[i] = (byte)var[i];
                }
                else
                {
                    array[i] = (byte)(var[i] + 256);
                }
            }
            return array;
        }

        public static void saveRMSString(string filename, string data)
        {
            DataOutputStream dataOutputStream = new DataOutputStream();
            try
            {
                dataOutputStream.writeUTF(data);
                saveRMS(filename, dataOutputStream.toByteArray());
                dataOutputStream.close();
            }
            catch (Exception ex)
            {
                Cout.println(ex.StackTrace);
            }
        }

        private static void _saveRMS(string filename, sbyte[] data)
        {
            using (ManualResetEventSlim done = new ManualResetEventSlim(false))
            {
                mainThreadQueue.Enqueue(() =>
                {
                    try
                    {
                        __saveRMS(filename, data);
                    }
                    finally
                    {
                        done.Set();
                    }
                });
                if (!done.Wait(DISPATCH_TIMEOUT_MS))
                {
                    Debug.LogError("TOO LONG TO SAVE RMS " + filename);
                }
            }
        }

        private static sbyte[] _loadRMS(string filename)
        {
            sbyte[] result = null;
            using (ManualResetEventSlim done = new ManualResetEventSlim(false))
            {
                mainThreadQueue.Enqueue(() =>
                {
                    try
                    {
                        result = __loadRMS(filename);
                    }
                    finally
                    {
                        done.Set();
                    }
                });
                if (!done.Wait(DISPATCH_TIMEOUT_MS))
                {
                    Debug.LogError("TOO LONG TO LOAD RMS " + filename);
                }
            }
            return result;
        }

        public static void update()
        {
            while (mainThreadQueue.TryDequeue(out Action work))
            {
                try
                {
                    work();
                }
                catch (Exception ex)
                {
                    Debug.LogException(ex);
                }
            }
        }

        public static int loadRMSInt(string file)
        {
            sbyte[] array = loadRMS(file);
            if (array == null)
            {
                return -1;
            }
            return array[0];
        }

        public static int loadRMSVersion(string file)
        {
            sbyte[] array = loadRMS(file);
            if (array == null)
            {
                return -1;
            }
            return array[0];
        }

        public static void saveRMSInt(string file, int x)
        {
            try
            {
                saveRMS(file, new sbyte[1] { (sbyte)x });
            }
            catch (Exception)
            {
            }
        }

        public static void saveRMSIntVersion(int x)
        {
            try
            {
                saveRMS("001000000011001000110011001000000100010100110010001000000011000000110011001000000100010100110010001000000011000100110011001000000100010000110010", new sbyte[1] { (sbyte)x });
            }
            catch (Exception)
            {
            }
        }

        private static void __saveRMS(string filename, sbyte[] data)
        {
            if (string.Equals(filename, "pass", StringComparison.OrdinalIgnoreCase))
            {
                PlayerPrefs.DeleteKey(filename + TabType.Tab1);
                return;
            }
            string value = ByteArrayToString(ArrayCast.cast(data));
            PlayerPrefs.SetString(filename + TabType.Tab1, value);
        }

        private static sbyte[] __loadRMS(string filename)
        {
            string @string = PlayerPrefs.GetString(filename + TabType.Tab1);
            byte[] array;
            try
            {
                array = StringToByteArray(@string);
            }
            catch (Exception ex)
            {
                Debug.LogError("PARSE RMS STRING FAIL " + ex.StackTrace);
                return null;
            }
            if (array.Length == 0)
            {
                return null;
            }
            return ArrayCast.cast(array);
        }

        public static void clearAll()
        {
            PlayerPrefs.DeleteAll();
        }

        public static void DeleteStorage(string path)
        {
            PlayerPrefs.DeleteKey(path);
        }

        public static string ByteArrayToString(byte[] ba)
        {
            return BitConverter.ToString(ba).Replace("-", string.Empty);
        }

        public static byte[] StringToByteArray(string hex)
        {
            int length = hex.Length;
            byte[] array = new byte[length / 2];
            for (int i = 0; i < length; i += 2)
            {
                array[i / 2] = Convert.ToByte(hex.Substring(i, 2), 16);
            }
            return array;
        }

        public static void deleteRecord(string name)
        {
            try
            {
                PlayerPrefs.DeleteKey(name);
            }
            catch (Exception ex)
            {
                Cout.println("loi xoa RMS --------------------------" + ex.ToString());
            }
        }

        public static void clearRMS()
        {
            LoginScr.ClearSessionPassword();
            deleteRecord("pass");
            deleteRecord("data");
            deleteRecord("dataVersion");
            deleteRecord("map");
            deleteRecord("mapVersion");
            deleteRecord("skill");
            deleteRecord("killVersion");
            deleteRecord("item");
            deleteRecord("itemVersion");
        }

        public static void saveIP(string strID)
        {
            saveRMSString("NRIPlink", strID);
        }

        public static string loadIP()
        {
            string text = loadRMSString("NRIPlink");
            if (text == null)
            {
                return null;
            }
            return text;
        }
    }
}