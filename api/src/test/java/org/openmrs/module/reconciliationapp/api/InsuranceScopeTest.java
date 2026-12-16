package org.openmrs.module.reconciliationapp.api;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;

import org.junit.Assert;
import org.junit.Test;

public class InsuranceScopeTest {

	private final InsuranceScope scope = new InsuranceScope(true,
			new HashSet<Integer>(Collections.singletonList(5)),
			new HashSet<Integer>(Collections.singletonList(2)),
			new HashSet<String>(Collections.singletonList("MUTUELLE")),
			new HashSet<Integer>(Arrays.asList(5, 6, 7)));

	@Test
	public void allowsFilter_shouldAllowVisibleGroupOnly() {
		Assert.assertTrue(scope.allowsFilter("group:2"));
		Assert.assertFalse(scope.allowsFilter("group:3"));
		Assert.assertFalse(scope.allowsFilter("group:abc"));
	}

	@Test
	public void allowsFilter_shouldMatchLegacyCategoryLinksByGroupName() {
		Assert.assertTrue(scope.allowsFilter("category:mutuelle"));
		Assert.assertFalse(scope.allowsFilter("category:RSSB"));
	}

	@Test
	public void allowsFilter_shouldAllowOnlyDirectlyAssignedInsurers() {
		Assert.assertTrue(scope.allowsFilter("id:5"));
		Assert.assertTrue(scope.allowsFilter("5"));
		Assert.assertFalse(scope.allowsFilter("id:6"));
		Assert.assertTrue(scope.allowsFilter(""));
	}

	@Test
	public void allowsInsurance_shouldCoverEveryGroupMember() {
		Assert.assertTrue(scope.allowsInsurance(6));
		Assert.assertFalse(scope.allowsInsurance(8));
		Assert.assertTrue(InsuranceScope.unrestricted().allowsInsurance(8));
	}
}
