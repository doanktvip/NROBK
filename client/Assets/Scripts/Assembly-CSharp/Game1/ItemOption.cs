namespace Game1
{
	public class ItemOption
	{
		public int param;

		public sbyte active;

		public sbyte activeCard;

		public ItemOptionTemplate optionTemplate;

		public ItemOption()
		{
		}

		public bool IsValidOption()
		{
			if (this != null && optionTemplate != null && optionTemplate.id != 21 && optionTemplate.id != 200 && optionTemplate.id != 72 && optionTemplate.id != 57 && optionTemplate.id != 58 && optionTemplate.id != 34 && optionTemplate.id != 35 && optionTemplate.id != 36 && optionTemplate.id != 102)
			{
				return optionTemplate.id != 107;
			}
			return false;
		}

		public ItemOption(int optionTemplateId, int param)
		{
			this.param = param;
			ItemOptionTemplate[] templates = GameScr.gI().iOptionTemplates;
			if (templates != null && optionTemplateId >= 0 && optionTemplateId < templates.Length)
			{
				optionTemplate = templates[optionTemplateId];
			}
		}

		public string getOptionString()
		{
			if (optionTemplate == null || optionTemplate.name == null)
			{
				return string.Empty;
			}
			return NinjaUtil.Replace(optionTemplate.name, "#", param + string.Empty);
		}

		public string getOptiongColor()
		{
			return NinjaUtil.Replace(optionTemplate.name, "$", string.Empty);
		}
	}
}
