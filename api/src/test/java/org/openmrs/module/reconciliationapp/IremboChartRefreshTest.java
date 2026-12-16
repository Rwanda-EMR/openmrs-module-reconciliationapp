package org.openmrs.module.reconciliationapp;

import org.junit.Assert;
import org.junit.Test;

public class IremboChartRefreshTest {

	@Test
	public void clamp_keepsTheDefaultAndTheAllowedRange() {
		Assert.assertEquals(30, IremboChartRefresh.clamp(""));
		Assert.assertEquals(30, IremboChartRefresh.clamp("soon"));
		Assert.assertEquals(10, IremboChartRefresh.clamp("1"));
		Assert.assertEquals(120, IremboChartRefresh.clamp("500"));
		Assert.assertEquals(45, IremboChartRefresh.clamp("45"));
	}
}
